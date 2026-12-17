package ai.dbmind.adapter.spi.schema;

import java.util.List;
import java.util.Objects;

/**
 * @param fields     indexed columns/paths in order; empty when the index is on expressions only
 * @param definition the engine's own definition (e.g. {@code CREATE INDEX ...}), for display
 */
public record SchemaIndex(String name, List<String> fields, boolean unique, boolean primary, String method,
        String definition) {

    public SchemaIndex {
        Objects.requireNonNull(name, "name");
        fields = fields == null ? List.of() : List.copyOf(fields);
    }
}
