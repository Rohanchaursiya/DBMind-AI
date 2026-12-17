package ai.dbmind.collector.discovery;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** The discovery_runs table seen as a work queue. */
@Component
class RunQueue {

    record ClaimedRun(UUID id, UUID workspaceId, UUID connectionId) {}

    private final JdbcClient jdbc;

    RunQueue(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Takes the oldest queued run. {@code FOR UPDATE SKIP LOCKED} lets several collectors poll at
     * once without taking the same run; the single UPDATE makes the claim atomic.
     */
    Optional<ClaimedRun> claimNext(Instant now) {
        return jdbc.sql("""
                UPDATE discovery_runs SET status = 'RUNNING', started_at = :now, attempts = attempts + 1
                WHERE id = (SELECT id FROM discovery_runs WHERE status = 'QUEUED'
                            ORDER BY queued_at FOR UPDATE SKIP LOCKED LIMIT 1)
                RETURNING id, workspace_id, connection_id""")
                .param("now", Timestamp.from(now))
                .query((rs, row) -> new ClaimedRun(rs.getObject("id", UUID.class),
                        rs.getObject("workspace_id", UUID.class), rs.getObject("connection_id", UUID.class)))
                .optional();
    }

    void succeed(UUID runId, UUID snapshotId, int entityCount, boolean changed, Instant now) {
        jdbc.sql("""
                UPDATE discovery_runs SET status = 'SUCCEEDED', finished_at = :now, snapshot_id = :snapshotId,
                       entity_count = :entityCount, changed = :changed, error = NULL
                WHERE id = :id AND status = 'RUNNING'""")
                .param("now", Timestamp.from(now))
                .param("snapshotId", snapshotId)
                .param("entityCount", entityCount)
                .param("changed", changed)
                .param("id", runId)
                .update();
    }

    void fail(UUID runId, String error, Instant now) {
        jdbc.sql("""
                UPDATE discovery_runs SET status = 'FAILED', finished_at = :now, error = :error
                WHERE id = :id AND status = 'RUNNING'""")
                .param("now", Timestamp.from(now))
                .param("error", error)
                .param("id", runId)
                .update();
    }

    /** Runs left RUNNING by a collector that stopped mid-run. */
    int failStale(Instant startedBefore, Instant now) {
        return jdbc.sql("""
                UPDATE discovery_runs SET status = 'FAILED', finished_at = :now,
                       error = 'Discovery was interrupted. Start it again.'
                WHERE status = 'RUNNING' AND started_at < :startedBefore""")
                .param("now", Timestamp.from(now))
                .param("startedBefore", Timestamp.from(startedBefore))
                .update();
    }
}
