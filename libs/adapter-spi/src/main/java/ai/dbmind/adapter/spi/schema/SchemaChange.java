package ai.dbmind.adapter.spi.schema;

import java.util.Objects;

/**
 * One difference between two snapshots.
 *
 * @param item   the field, index or relationship concerned; null for entity-level changes
 * @param before the old value (e.g. the old type); null when something was added
 * @param after  the new value; null when something was removed
 */
public record SchemaChange(Type type, EntityRef entity, String item, String before, String after) {

    public enum Type {
        ENTITY_ADDED(false),
        ENTITY_REMOVED(true),
        ENTITY_KIND_CHANGED(true),
        FIELD_ADDED(false),
        FIELD_REMOVED(true),
        FIELD_TYPE_CHANGED(true),
        FIELD_NULLABILITY_CHANGED(false),
        FIELD_DEFAULT_CHANGED(false),
        FIELD_PRIMARY_KEY_CHANGED(false),
        INDEX_ADDED(false),
        INDEX_REMOVED(false),
        INDEX_CHANGED(false),
        RELATIONSHIP_ADDED(false),
        RELATIONSHIP_REMOVED(false);

        private final boolean breaking;

        Type(boolean breaking) {
            this.breaking = breaking;
        }
    }

    public SchemaChange {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(entity, "entity");
    }

    /**
     * Whether queries written against the old structure may fail against the new one: something was
     * removed or retyped, or a field became required (inserts that omit it now fail).
     */
    public boolean breaking() {
        return type.breaking || (type == Type.FIELD_NULLABILITY_CHANGED && "not null".equals(after));
    }
}
