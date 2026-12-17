package ai.dbmind.adapter.spi.schema;

import java.util.List;
import java.util.Objects;

/**
 * A column, or a (possibly nested) document field.
 *
 * @param name          column name, or dotted path for nested document fields ({@code address.city})
 * @param dataType      the declared type; for documents the most common observed type
 * @param observedTypes documents only: every type seen for this field (inconsistent types show up here)
 * @param frequency     documents only: share of sampled documents that contain the field (0..1)
 */
public record SchemaField(
        String name,
        String dataType,
        boolean nullable,
        String defaultValue,
        boolean primaryKey,
        String comment,
        List<String> observedTypes,
        Double frequency) {

    public SchemaField {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(dataType, "dataType");
        observedTypes = observedTypes == null ? List.of() : List.copyOf(observedTypes);
    }

    public static SchemaField column(String name, String dataType, boolean nullable, String defaultValue,
            boolean primaryKey, String comment) {
        return new SchemaField(name, dataType, nullable, defaultValue, primaryKey, comment, List.of(), null);
    }
}
