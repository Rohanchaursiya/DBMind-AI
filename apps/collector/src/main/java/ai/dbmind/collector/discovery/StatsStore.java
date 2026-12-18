package ai.dbmind.collector.discovery;

import ai.dbmind.adapter.spi.stats.DatabaseStats;
import ai.dbmind.adapter.spi.stats.Metric;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Writes database statistics; the API's overview module reads them. */
@Component
class StatsStore {

    private final JdbcClient jdbc;

    StatsStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    void save(UUID connectionId, UUID runId, DatabaseStats stats, Instant collectedAt) {
        UUID statsId = UUID.randomUUID();
        jdbc.sql("INSERT INTO database_stats (id, connection_id, run_id, collected_at) VALUES (?, ?, ?, ?)")
                .params(statsId, connectionId, runId, java.sql.Timestamp.from(collectedAt))
                .update();
        for (Metric metric : stats.metrics()) {
            jdbc.sql("INSERT INTO database_stat_values (stats_id, metric, status, value, reason) VALUES (?, ?, ?, ?, ?)")
                    .params(statsId, metric.key().name(), metric.status().name(), metric.value(), metric.reason())
                    .update();
        }
    }
}
