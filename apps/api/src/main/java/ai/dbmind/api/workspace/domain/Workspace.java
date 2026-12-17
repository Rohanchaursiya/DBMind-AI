package ai.dbmind.api.workspace.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Aggregate root: a workspace inside an organization. */
public final class Workspace {

    private final UUID id;
    private final UUID organizationId;
    private final Instant createdAt;
    private WorkspaceName name;

    private Workspace(UUID id, UUID organizationId, WorkspaceName name, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.name = Objects.requireNonNull(name, "name");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public static Workspace create(UUID id, UUID organizationId, WorkspaceName name, Instant now) {
        return new Workspace(id, organizationId, name, now);
    }

    public static Workspace restore(UUID id, UUID organizationId, WorkspaceName name, Instant createdAt) {
        return new Workspace(id, organizationId, name, createdAt);
    }

    public void rename(WorkspaceName newName) {
        this.name = Objects.requireNonNull(newName, "newName");
    }

    public UUID id() {
        return id;
    }

    public UUID organizationId() {
        return organizationId;
    }

    public WorkspaceName name() {
        return name;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
