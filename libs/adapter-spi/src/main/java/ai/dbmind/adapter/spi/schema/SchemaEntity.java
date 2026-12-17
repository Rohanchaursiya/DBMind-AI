package ai.dbmind.adapter.spi.schema;

import java.util.List;
import java.util.Objects;

/**
 * A table, view or collection with its fields and indexes.
 *
 * @param estimatedRows the engine's estimate (not a count), or null when unknown
 * @param sizeBytes     on-disk size including indexes, or null when unknown
 */
public record SchemaEntity(
        EntityRef ref,
        EntityKind kind,
        Long estimatedRows,
        Long sizeBytes,
        String comment,
        List<SchemaField> fields,
        List<SchemaIndex> indexes) {

    public SchemaEntity {
        Objects.requireNonNull(ref, "ref");
        Objects.requireNonNull(kind, "kind");
        fields = fields == null ? List.of() : List.copyOf(fields);
        indexes = indexes == null ? List.of() : List.copyOf(indexes);
    }
}
