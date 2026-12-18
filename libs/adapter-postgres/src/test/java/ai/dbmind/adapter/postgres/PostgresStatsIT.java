package ai.dbmind.adapter.postgres;

import static org.assertj.core.api.Assertions.assertThat;

import ai.dbmind.adapter.spi.ConnectionConfig;
import ai.dbmind.adapter.spi.DatabaseType;
import ai.dbmind.adapter.spi.stats.DatabaseStats;
import ai.dbmind.adapter.spi.stats.MetricKey;
import ai.dbmind.adapter.spi.stats.MetricStatus;
import java.sql.DriverManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class PostgresStatsIT {

    @Container
    static final PostgreSQLContainer PG = new PostgreSQLContainer("postgres:17-alpine")
            .withCommand("postgres", "-c", "autovacuum=off"); // so that "not analyzed yet" stays true

    @BeforeAll
    static void createTables() throws Exception {
        sql("""
                CREATE TABLE customers (id bigint PRIMARY KEY, email text UNIQUE);
                INSERT INTO customers SELECT i, 'user' || i FROM generate_series(1, 500) i;
                CREATE TABLE orders (id bigint PRIMARY KEY, customer_id bigint REFERENCES customers);
                CREATE EXTENSION pg_stat_statements;
                -- An account with no monitoring role and no table access
                CREATE ROLE reader LOGIN PASSWORD 'reader';
                """);
    }

    @Test
    void aPlainAccountReadsSizeIndexesActivityAndUptime() {
        DatabaseStats stats = collect();

        assertThat(stats.metrics()).extracting(m -> m.key() + ":" + m.status()).doesNotContain(
                "DATABASE_SIZE:UNAVAILABLE", "INDEX_COUNT:UNAVAILABLE", "CONNECTIONS:UNAVAILABLE", "UPTIME:UNAVAILABLE");
        assertThat(stats.get(MetricKey.DATABASE_SIZE).value()).isGreaterThan(1_000_000);
        // customers_pkey, customers_email_key, orders_pkey; not the extension's or the system's
        assertThat(stats.get(MetricKey.INDEX_COUNT).value()).isEqualTo(3);
        assertThat(stats.get(MetricKey.INDEX_SIZE).value()).isPositive();
        assertThat(stats.get(MetricKey.CONNECTIONS).value()).isGreaterThanOrEqualTo(1);
        assertThat(stats.get(MetricKey.CACHE_HIT_RATIO).value()).isBetween(0.0, 1.0);
        assertThat(stats.get(MetricKey.UPTIME).value()).isPositive();
    }

    @Test
    void rowEstimatesAreUnknownUntilAnalyzedNotZero() throws Exception {
        var before = collect().get(MetricKey.ESTIMATED_ROWS);
        assertThat(before.status()).isEqualTo(MetricStatus.UNAVAILABLE);
        assertThat(before.value()).isNull();
        assertThat(before.reason()).contains("ANALYZE");

        sql("ANALYZE");

        assertThat(collect().get(MetricKey.ESTIMATED_ROWS).value()).isEqualTo(500);
    }

    private static DatabaseStats collect() {
        return new PostgresAdapter().collectStats(new ConnectionConfig(DatabaseType.POSTGRESQL, PG.getHost(),
                PG.getFirstMappedPort(), PG.getDatabaseName(), "reader", "reader".toCharArray(), false, null));
    }

    private static void sql(String sql) throws Exception {
        try (var conn = DriverManager.getConnection(PG.getJdbcUrl(), PG.getUsername(), PG.getPassword());
                var st = conn.createStatement()) {
            st.execute(sql);
        }
    }
}
