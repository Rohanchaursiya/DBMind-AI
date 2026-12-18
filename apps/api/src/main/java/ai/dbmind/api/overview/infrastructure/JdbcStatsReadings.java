package ai.dbmind.api.overview.infrastructure;

import ai.dbmind.adapter.spi.stats.MetricStatus;
import ai.dbmind.api.overview.application.StatsReadings;
import java.util.HashMap;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** SQL over the database_stats tables the collector writes. */
@Repository
class JdbcStatsReadings implements StatsReadings {

    private final JdbcClient jdbc;

    JdbcStatsReadings(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Reading> latest(UUID connectionId) {
        return jdbc.sql("""
                SELECT id, collected_at FROM database_stats
                WHERE connection_id = ? ORDER BY collected_at DESC LIMIT 1""")
                .param(connectionId)
                .query((rs, row) -> {
                    UUID statsId = rs.getObject("id", UUID.class);
                    return new Reading(rs.getTimestamp("collected_at").toInstant(), values(statsId));
                })
                .optional();
    }

    private java.util.Map<String, Value> values(UUID statsId) {
        var values = new HashMap<String, Value>();
        jdbc.sql("SELECT metric, status, value, reason FROM database_stat_values WHERE stats_id = ?")
                .param(statsId)
                .query((rs, row) -> {
                    double value = rs.getDouble("value");
                    return values.put(rs.getString("metric"), new Value(MetricStatus.valueOf(rs.getString("status")),
                            rs.wasNull() ? null : value, rs.getString("reason")));
                })
                .list();
        return values;
    }
}
