package ai.dbmind.adapter.spi.schema;

import ai.dbmind.adapter.spi.schema.SchemaChange.Type;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Compares two structures. Pure and deterministic: the same inputs always give the same changes, in
 * the same order (by entity, then kind of change, then item).
 *
 * <p>Like {@link SchemaModel#fingerprint()}, fields inferred from a document sample are compared
 * only when present in at least 5% of the sample, and only by their dominant type, so that sampling
 * noise is not reported as a change.
 */
public final class SchemaDiff {

    private SchemaDiff() {}

    public static List<SchemaChange> between(SchemaModel before, SchemaModel after) {
        Map<EntityRef, SchemaEntity> old = byRef(before.entities());
        Map<EntityRef, SchemaEntity> now = byRef(after.entities());
        var changes = new ArrayList<SchemaChange>();

        now.forEach((ref, entity) -> {
            SchemaEntity previous = old.get(ref);
            if (previous == null) {
                changes.add(new SchemaChange(Type.ENTITY_ADDED, ref, null, null, entity.kind().name()));
            } else {
                compareEntity(previous, entity, changes);
            }
        });
        old.forEach((ref, entity) -> {
            if (!now.containsKey(ref)) {
                changes.add(new SchemaChange(Type.ENTITY_REMOVED, ref, null, entity.kind().name(), null));
            }
        });
        compareRelationships(before.relationships(), after.relationships(), changes);

        changes.sort(Comparator.comparing(SchemaChange::entity)
                .thenComparing(SchemaChange::type)
                .thenComparing(change -> Objects.toString(change.item(), "")));
        return List.copyOf(changes);
    }

    private static void compareEntity(SchemaEntity before, SchemaEntity after, List<SchemaChange> changes) {
        EntityRef ref = after.ref();
        if (before.kind() != after.kind()) {
            changes.add(new SchemaChange(Type.ENTITY_KIND_CHANGED, ref, null, before.kind().name(), after.kind().name()));
        }

        Map<String, SchemaField> oldFields = comparableFields(before);
        Map<String, SchemaField> newFields = comparableFields(after);
        newFields.forEach((name, field) -> {
            SchemaField previous = oldFields.get(name);
            if (previous == null) {
                changes.add(new SchemaChange(Type.FIELD_ADDED, ref, name, null, field.dataType()));
                return;
            }
            if (!previous.dataType().equals(field.dataType())) {
                changes.add(new SchemaChange(Type.FIELD_TYPE_CHANGED, ref, name, previous.dataType(), field.dataType()));
            }
            if (isSampled(field)) {
                return; // nullability and defaults of sampled fields are statistics, not declarations
            }
            if (previous.nullable() != field.nullable()) {
                changes.add(new SchemaChange(Type.FIELD_NULLABILITY_CHANGED, ref, name, nullability(previous),
                        nullability(field)));
            }
            if (!Objects.equals(previous.defaultValue(), field.defaultValue())) {
                changes.add(new SchemaChange(Type.FIELD_DEFAULT_CHANGED, ref, name, previous.defaultValue(),
                        field.defaultValue()));
            }
            if (previous.primaryKey() != field.primaryKey()) {
                changes.add(new SchemaChange(Type.FIELD_PRIMARY_KEY_CHANGED, ref, name,
                        String.valueOf(previous.primaryKey()), String.valueOf(field.primaryKey())));
            }
        });
        oldFields.forEach((name, field) -> {
            if (!newFields.containsKey(name)) {
                changes.add(new SchemaChange(Type.FIELD_REMOVED, ref, name, field.dataType(), null));
            }
        });

        Map<String, SchemaIndex> oldIndexes = byKey(before.indexes(), SchemaIndex::name);
        Map<String, SchemaIndex> newIndexes = byKey(after.indexes(), SchemaIndex::name);
        newIndexes.forEach((name, index) -> {
            SchemaIndex previous = oldIndexes.get(name);
            if (previous == null) {
                changes.add(new SchemaChange(Type.INDEX_ADDED, ref, name, null, describe(index)));
            } else if (!previous.fields().equals(index.fields()) || previous.unique() != index.unique()) {
                changes.add(new SchemaChange(Type.INDEX_CHANGED, ref, name, describe(previous), describe(index)));
            }
        });
        oldIndexes.forEach((name, index) -> {
            if (!newIndexes.containsKey(name)) {
                changes.add(new SchemaChange(Type.INDEX_REMOVED, ref, name, describe(index), null));
            }
        });
    }

    private static void compareRelationships(List<SchemaRelationship> before, List<SchemaRelationship> after,
            List<SchemaChange> changes) {
        Map<String, SchemaRelationship> old = byKey(before, SchemaDiff::relationshipKey);
        Map<String, SchemaRelationship> now = byKey(after, SchemaDiff::relationshipKey);
        now.forEach((key, relationship) -> {
            if (!old.containsKey(key)) {
                changes.add(new SchemaChange(Type.RELATIONSHIP_ADDED, relationship.from(), describe(relationship), null,
                        relationship.origin().name()));
            }
        });
        old.forEach((key, relationship) -> {
            if (!now.containsKey(key)) {
                changes.add(new SchemaChange(Type.RELATIONSHIP_REMOVED, relationship.from(), describe(relationship),
                        relationship.origin().name(), null));
            }
        });
    }

    private static Map<String, SchemaField> comparableFields(SchemaEntity entity) {
        return entity.fields().stream()
                .filter(field -> !isSampled(field) || field.frequency() >= SchemaModel.FINGERPRINT_MIN_FREQUENCY)
                .collect(Collectors.toMap(SchemaField::name, Function.identity(), (a, b) -> a, LinkedHashMap::new));
    }

    private static boolean isSampled(SchemaField field) {
        return field.frequency() != null;
    }

    private static String nullability(SchemaField field) {
        return field.nullable() ? "nullable" : "not null";
    }

    private static String describe(SchemaIndex index) {
        return (index.unique() ? "unique " : "") + "(" + String.join(", ", index.fields()) + ")";
    }

    /** "customer_id → public.customers(id)" */
    private static String describe(SchemaRelationship relationship) {
        return String.join(", ", relationship.fromFields()) + " → " + relationship.to() + "("
                + String.join(", ", relationship.toFields()) + ")";
    }

    private static String relationshipKey(SchemaRelationship r) {
        return r.from() + "|" + r.fromFields() + "|" + r.to() + "|" + r.toFields() + "|" + r.origin();
    }

    private static Map<EntityRef, SchemaEntity> byRef(List<SchemaEntity> entities) {
        return byKey(entities, SchemaEntity::ref);
    }

    private static <K, V> Map<K, V> byKey(List<V> values, Function<V, K> key) {
        return values.stream().collect(Collectors.toMap(key, Function.identity(), (a, b) -> a, LinkedHashMap::new));
    }
}
