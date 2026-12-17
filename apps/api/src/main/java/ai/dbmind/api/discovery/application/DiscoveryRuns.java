package ai.dbmind.api.discovery.application;

import ai.dbmind.api.discovery.domain.DiscoveryRun;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port: the run table, which is also the collector's queue. */
public interface DiscoveryRuns {

    /**
     * Queues the run unless the connection already has a queued or running one.
     *
     * @return the queued run, or the connection's run that was already active
     */
    DiscoveryRun enqueue(DiscoveryRun run);

    List<DiscoveryRun> recent(UUID workspaceId, UUID connectionId, int limit);

    Optional<DiscoveryRun> find(UUID workspaceId, UUID connectionId, UUID runId);
}
