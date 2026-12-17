package ai.dbmind.api.discovery.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * One attempt to read a database's structure. Created here (QUEUED); moved through RUNNING to
 * SUCCEEDED or FAILED by the collector.
 */
public record DiscoveryRun(
        UUID id,
        UUID workspaceId,
        UUID connectionId,
        Status status,
        Trigger trigger,
        UUID requestedBy,
        Instant queuedAt,
        Instant startedAt,
        Instant finishedAt,
        Integer entityCount,
        Boolean changed,
        String error) {

    public enum Status {
        QUEUED,
        RUNNING,
        SUCCEEDED,
        FAILED;

        public boolean active() {
            return this == QUEUED || this == RUNNING;
        }
    }

    public enum Trigger {
        MANUAL,
        CONNECTION_CREATED,
        CONNECTION_RECONFIGURED
    }

    public DiscoveryRun {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(workspaceId, "workspaceId");
        Objects.requireNonNull(connectionId, "connectionId");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(trigger, "trigger");
        Objects.requireNonNull(queuedAt, "queuedAt");
    }

    public static DiscoveryRun queue(UUID id, UUID workspaceId, UUID connectionId, Trigger trigger, UUID requestedBy,
            Instant now) {
        return new DiscoveryRun(id, workspaceId, connectionId, Status.QUEUED, trigger, requestedBy, now, null, null,
                null, null, null);
    }
}
