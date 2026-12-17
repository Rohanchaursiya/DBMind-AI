package ai.dbmind.adapter.postgres;

import static org.assertj.core.api.Assertions.assertThat;

import ai.dbmind.adapter.spi.Capability;
import ai.dbmind.adapter.spi.ConnectionConfig;
import ai.dbmind.adapter.spi.DatabaseType;
import java.sql.DriverManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class PostgresAdapterIT {

    @Container
    static final PostgreSQLContainer PG = new PostgreSQLContainer("postgres:17-alpine");

    private final PostgresAdapter adapter = new PostgresAdapter();

    @BeforeAll
    static void createReadOnlyUser() throws Exception {
        try (var conn = DriverManager.getConnection(PG.getJdbcUrl(), PG.getUsername(), PG.getPassword());
                var st = conn.createStatement()) {
            st.execute("CREATE ROLE reader LOGIN PASSWORD 'reader'");
            st.execute("GRANT pg_monitor TO reader");
            st.execute("CREATE TABLE orders (id int primary key)");
            st.execute("GRANT SELECT ON orders TO reader");
        }
    }

    @Test
    void readOnlyAccountConnectsWithoutWriteWarnings() {
        var result = adapter.testConnection(config("reader", "reader"));

        assertThat(result.ok()).isTrue();
        assertThat(result.serverVersion()).startsWith("17");
        assertThat(result.capabilities()).contains(Capability.ACTIVE_CONNECTIONS);
        assertThat(result.capabilities()).doesNotContain(Capability.QUERY_STATS);
        assertThat(result.warnings()).anyMatch(w -> w.contains("pg_stat_statements"));
        assertThat(result.warnings()).noneMatch(w -> w.contains("modify data") || w.contains("superuser"));
    }

    @Test
    void superuserIsFlagged() {
        var result = adapter.testConnection(config(PG.getUsername(), PG.getPassword()));

        assertThat(result.ok()).isTrue();
        assertThat(result.warnings()).anyMatch(w -> w.contains("superuser"));
    }

    @Test
    void sessionsAreReadOnly() throws Exception {
        try (var conn = PostgresAdapter.open(config(PG.getUsername(), PG.getPassword()));
                var st = conn.createStatement();
                var rs = st.executeQuery("SHOW default_transaction_read_only")) {
            rs.next();
            assertThat(rs.getString(1)).isEqualTo("on");
        }
    }

    @Test
    void wrongPasswordFailsWithoutLeakingIt() {
        var result = adapter.testConnection(config("reader", "not-the-password"));

        assertThat(result.ok()).isFalse();
        assertThat(result.error()).doesNotContain("not-the-password");
    }

    private static ConnectionConfig config(String user, String password) {
        return new ConnectionConfig(DatabaseType.POSTGRESQL, PG.getHost(), PG.getFirstMappedPort(),
                PG.getDatabaseName(), user, password.toCharArray(), false, null);
    }
}
