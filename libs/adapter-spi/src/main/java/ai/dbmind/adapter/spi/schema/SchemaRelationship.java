package ai.dbmind.adapter.spi.schema;

import java.util.List;
import java.util.Objects;

/**
 * {@code from.fromFields} refers to {@code to.toFields}.
 *
 * @param name       the constraint name for confirmed relationships
 * @param confidence inferred relationships only: how sure DBMind is (0..1)
 */
public record SchemaRelationship(
        EntityRef from,
        List<String> fromFields,
        EntityRef to,
        List<String> toFields,
        RelationshipOrigin origin,
        String name,
        Double confidence) {

    public SchemaRelationship {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(origin, "origin");
        fromFields = List.copyOf(fromFields);
        toFields = List.copyOf(toFields);
    }

    public static SchemaRelationship foreignKey(String name, EntityRef from, List<String> fromFields, EntityRef to,
            List<String> toFields) {
        return new SchemaRelationship(from, fromFields, to, toFields, RelationshipOrigin.CONFIRMED, name, null);
    }
}
