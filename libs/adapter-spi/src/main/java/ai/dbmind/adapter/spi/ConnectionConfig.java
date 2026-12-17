package ai.dbmind.adapter.spi;

import java.util.Objects;

/**
 * Decrypted connection settings. Only ever built in memory inside the collector/adapter layer;
 * never serialized, logged, or sent to the AI service.
 */
public record ConnectionConfig(
        DatabaseType type,
        String host,
        int port,
        String database,
        String username,
        char[] password,
        boolean tls,
        String uri) {

    public ConnectionConfig {
        Objects.requireNonNull(type, "type");
    }

    @Override
    public String toString() {
        // Redact secrets so accidental logging is safe.
        return "ConnectionConfig[type=%s, host=%s, port=%d, database=%s, username=%s, tls=%s]"
                .formatted(type, host, port, database, username, tls);
    }
}
