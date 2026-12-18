package ai.dbmind.api.overview.application;

import ai.dbmind.adapter.spi.stats.MetricStatus;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Statistics the collector stored. */
public interface StatsReadings {

    Optional<Reading> latest(UUID connectionId);

    /** @param values by metric name, as stored; names unknown to this version are ignored */
    record Reading(Instant collectedAt, Map<String, Value> values) {}

    record Value(MetricStatus status, Double value, String reason) {}
}
