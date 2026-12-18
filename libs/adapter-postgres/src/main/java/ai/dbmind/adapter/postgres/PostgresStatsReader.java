package ai.dbmind.adapter.postgres;

import static ai.dbmind.adapter.spi.stats.MetricKey.CACHE_HIT_RATIO;
import static ai.dbmind.adapter.spi.stats.MetricKey.CONNECTIONS;
import static ai.dbmind.adapter.spi.stats.MetricKey.DATABASE_SIZE;
import static ai.dbmind.adapter.spi.stats.MetricKey.ESTIMATED_ROWS;
import static ai.dbmind.adapter.spi.stats.MetricKey.INDEX_COUNT;
import static ai.dbmind.adapter.spi.stats.MetricKey.INDEX_SIZE;
import static ai.dbmind.adapter.spi.stats.MetricKey.UPTIME;

import ai.dbmind.adapter.spi.stats.DatabaseStats;
import ai.dbmind.adapter.spi.stats.Metric;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

/**
 * Reads statistics from the catalog and the statistics views, which every account may read: no
 * table is scanned. Application schemas only (system schemas and extension objects are left out).
 */
final class PostgresStatsReader {

    private static final String USER_RELATIONS = """
            FROM pg_class c
            JOIN pg_namespace n ON n.oid = c.relnamespace
            WHERE n.nspname NOT IN ('pg_catalog', 'information_schema')
              AND n.nspname NOT LIKE 'pg\\_toast%'
              AND NOT EXISTS (SELECT 1 FROM pg_depend d
                              WHERE d.classid = 'pg_class'::regclass AND d.objid = c.oid AND d.deptype = 'e')
            """;

    private final Connection conn;

    PostgresStatsReader(Connection conn) {
        this.conn = conn;
    }

    DatabaseStats read() {
        return new DatabaseStats.Collector()
                .measure(List.of(DATABASE_SIZE),
                        () -> List.of(Metric.available(DATABASE_SIZE,
                                number("SELECT pg_database_size(current_database())"))),
                        () -> "The database size could not be read.")
                .measure(List.of(INDEX_COUNT, INDEX_SIZE), this::indexes,
                        () -> "Index statistics could not be read.")
                .measure(List.of(ESTIMATED_ROWS), this::estimatedRows,
                        () -> "Table statistics could not be read.")
                .measure(List.of(CONNECTIONS),
                        () -> List.of(Metric.available(CONNECTIONS, number(
                                "SELECT count(*) FROM pg_stat_activity WHERE datname = current_database()"))),
                        () -> "Session statistics could not be read.")
                .measure(List.of(CACHE_HIT_RATIO), this::cacheHitRatio,
                        () -> "Database statistics could not be read.")
                .measure(List.of(UPTIME),
                        () -> List.of(Metric.available(UPTIME,
                                number("SELECT extract(epoch FROM now() - pg_postmaster_start_time())"))),
                        () -> "The server start time could not be read.")
                .build();
    }

    private List<Metric> indexes() throws SQLException {
        try (Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery("SELECT count(*), coalesce(sum(pg_relation_size(c.oid)), 0) "
                        + USER_RELATIONS + " AND c.relkind IN ('i', 'I')")) {
            rs.next();
            return List.of(Metric.available(INDEX_COUNT, rs.getLong(1)), Metric.available(INDEX_SIZE, rs.getLong(2)));
        }
    }

    /** reltuples is -1 until a table is first vacuumed or analyzed: unknown, not empty. */
    private List<Metric> estimatedRows() throws SQLException {
        try (Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery("SELECT count(*), count(*) FILTER (WHERE c.reltuples >= 0), "
                        + "coalesce(sum(c.reltuples) FILTER (WHERE c.reltuples >= 0), 0) "
                        + USER_RELATIONS + " AND c.relkind IN ('r', 'm')")) {
            rs.next();
            long tables = rs.getLong(1);
            long analyzed = rs.getLong(2);
            if (tables > 0 && analyzed == 0) {
                return List.of(Metric.unavailable(ESTIMATED_ROWS,
                        "No table has been analyzed yet. Postgres estimates rows after ANALYZE or autovacuum."));
            }
            return List.of(Metric.available(ESTIMATED_ROWS, Math.round(rs.getDouble(3))));
        }
    }

    private List<Metric> cacheHitRatio() throws SQLException {
        try (Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery(
                        "SELECT blks_hit, blks_read FROM pg_stat_database WHERE datname = current_database()")) {
            if (!rs.next() || rs.getLong(1) + rs.getLong(2) == 0) {
                return List.of(Metric.unavailable(CACHE_HIT_RATIO, "No reads have been recorded since statistics were reset."));
            }
            long hits = rs.getLong(1);
            return List.of(Metric.available(CACHE_HIT_RATIO, (double) hits / (hits + rs.getLong(2))));
        }
    }

    private double number(String sql) throws SQLException {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getDouble(1);
        }
    }
}
