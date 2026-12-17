package ai.dbmind.collector.discovery;

import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Reads what the collector needs to know about a connection: where it points and its sealed secret. */
@Component
class TargetDatabase {

    record Target(UUID id, String type, String host, Integer port, String databaseName, String username,
            boolean tls, byte[] sealedSecret) {

        @Override
        public String toString() {
            return "Target[%s %s %s:%s/%s]".formatted(id, type, host, port, databaseName);
        }
    }

    private final JdbcClient jdbc;

    TargetDatabase(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Optional<Target> find(UUID connectionId) {
        return jdbc.sql("""
                SELECT id, db_type, host, port, database_name, username, tls_enabled, credentials_encrypted
                FROM db_connections WHERE id = ?""")
                .param(connectionId)
                .query((rs, row) -> new Target(rs.getObject("id", UUID.class), rs.getString("db_type"),
                        rs.getString("host"), (Integer) rs.getObject("port"), rs.getString("database_name"),
                        rs.getString("username"), rs.getBoolean("tls_enabled"), rs.getBytes("credentials_encrypted")))
                .optional();
    }
}
