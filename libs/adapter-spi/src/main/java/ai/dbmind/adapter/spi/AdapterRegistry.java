package ai.dbmind.adapter.spi;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class AdapterRegistry {

    private final Map<DatabaseType, DatabaseAdapter> adapters = new EnumMap<>(DatabaseType.class);

    public AdapterRegistry(List<DatabaseAdapter> all) {
        for (DatabaseAdapter adapter : all) {
            if (adapters.putIfAbsent(adapter.type(), adapter) != null) {
                throw new IllegalStateException("Duplicate adapter for " + adapter.type());
            }
        }
    }

    public DatabaseAdapter get(DatabaseType type) {
        DatabaseAdapter adapter = adapters.get(type);
        if (adapter == null) {
            throw new IllegalArgumentException("No adapter registered for " + type);
        }
        return adapter;
    }
}
