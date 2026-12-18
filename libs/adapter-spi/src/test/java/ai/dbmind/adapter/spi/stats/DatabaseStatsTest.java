package ai.dbmind.adapter.spi.stats;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.SQLException;
import java.util.List;
import org.junit.jupiter.api.Test;

class DatabaseStatsTest {

    @Test
    void everyMetricIsReportedInAFixedOrder() {
        var stats = DatabaseStats.of(List.of(Metric.available(MetricKey.UPTIME, 60),
                Metric.available(MetricKey.DATABASE_SIZE, 1024)));

        assertThat(stats.metrics()).extracting(Metric::key).containsExactly(MetricKey.values());
        assertThat(stats.get(MetricKey.DATABASE_SIZE).value()).isEqualTo(1024);
        assertThat(stats.get(MetricKey.CONNECTIONS)).satisfies(metric -> {
            assertThat(metric.status()).isEqualTo(MetricStatus.UNAVAILABLE);
            assertThat(metric.value()).isNull();
            assertThat(metric.reason()).isEqualTo(DatabaseStats.NOT_REPORTED);
        });
    }

    @Test
    void aMissingValueIsNeverSilent() {
        assertThatThrownBy(() -> new Metric(MetricKey.UPTIME, MetricStatus.AVAILABLE, null, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Metric(MetricKey.UPTIME, MetricStatus.UNAVAILABLE, null, " "))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Metric(MetricKey.UPTIME, MetricStatus.NOT_SUPPORTED, 0.0, "no"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void oneFailingMeasurementOnlyAffectsItsOwnMetrics() {
        var stats = new DatabaseStats.Collector()
                .measure(List.of(MetricKey.DATABASE_SIZE), () -> List.of(Metric.available(MetricKey.DATABASE_SIZE, 10)),
                        () -> "unused")
                .measure(List.of(MetricKey.CONNECTIONS, MetricKey.UPTIME), () -> {
                    throw new SQLException("permission denied");
                }, () -> "Grant the monitoring role.")
                .build();

        assertThat(stats.get(MetricKey.DATABASE_SIZE).status()).isEqualTo(MetricStatus.AVAILABLE);
        assertThat(stats.get(MetricKey.CONNECTIONS).reason()).isEqualTo("Grant the monitoring role.");
        assertThat(stats.get(MetricKey.UPTIME).reason()).isEqualTo("Grant the monitoring role.");
    }
}
