package ai.dbmind.adapter.spi.schema;

import java.util.Objects;

/** Identifies an entity within a snapshot: schema (or database, for MongoDB) plus name. */
public record EntityRef(String schema, String name) implements Comparable<EntityRef> {

    public EntityRef {
        Objects.requireNonNull(schema, "schema");
        Objects.requireNonNull(name, "name");
    }

    @Override
    public int compareTo(EntityRef other) {
        int bySchema = schema.compareTo(other.schema);
        return bySchema != 0 ? bySchema : name.compareTo(other.name);
    }

    @Override
    public String toString() {
        return schema + "." + name;
    }
}
