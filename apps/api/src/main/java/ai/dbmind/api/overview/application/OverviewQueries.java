package ai.dbmind.api.overview.application;

import ai.dbmind.adapter.spi.stats.Metric;
import ai.dbmind.adapter.spi.stats.MetricKey;
import ai.dbmind.adapter.spi.stats.MetricStatus;
import ai.dbmind.api.connection.api.ConnectionDirectory;
import ai.dbmind.api.shared.error.NotFoundException;
import ai.dbmind.api.workspace.api.WorkspaceAccess;
import ai.dbmind.api.workspace.api.WorkspaceRole;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What the Overview page reads. Any workspace member may see it. */
@Service
public class OverviewQueries {

    static final String NOT_COLLECTED_YET = "Statistics are read with each successful discovery; none has finished yet.";
    static final String NOT_COLLECTED = "This metric was not collected. Run a discovery to read it.";

    private final StatsReadings readings;
    private final ConnectionDirectory connections;
    private final WorkspaceAccess access;

    OverviewQueries(StatsReadings readings, ConnectionDirectory connections, WorkspaceAccess access) {
        this.readings = readings;
        this.connections = connections;
        this.access = access;
    }

    /** @param collectedAt null before the first reading */
    public record Overview(Instant collectedAt, List<Metric> metrics) {}

    /** Every metric, always in the same order; one without a stored value says why. */
    @Transactional(readOnly = true)
    public Overview overview(UUID workspaceId, UUID connectionId) {
        access.require(workspaceId, WorkspaceRole.VIEWER);
        if (!connections.exists(workspaceId, connectionId)) {
            throw new NotFoundException("connection.not_found", "This connection does not exist.");
        }
        return readings.latest(connectionId)
                .map(reading -> new Overview(reading.collectedAt(), metrics(reading.values(), NOT_COLLECTED)))
                .orElseGet(() -> new Overview(null, metrics(Map.of(), NOT_COLLECTED_YET)));
    }

    private static List<Metric> metrics(Map<String, StatsReadings.Value> stored, String missing) {
        return Arrays.stream(MetricKey.values())
                .map(key -> {
                    StatsReadings.Value value = stored.get(key.name());
                    if (value == null) {
                        return Metric.unavailable(key, missing);
                    }
                    return value.status() == MetricStatus.AVAILABLE
                            ? Metric.available(key, value.value())
                            : new Metric(key, value.status(), null, value.reason());
                })
                .toList();
    }
}
