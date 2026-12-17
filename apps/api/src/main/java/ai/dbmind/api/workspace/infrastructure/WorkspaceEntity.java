package ai.dbmind.api.workspace.infrastructure;

import ai.dbmind.api.workspace.domain.Workspace;
import ai.dbmind.api.workspace.domain.WorkspaceName;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "workspaces")
class WorkspaceEntity {

    @Id
    private UUID id;

    @Column(name = "organization_id", nullable = false, updatable = false)
    private UUID organizationId;

    @Column(nullable = false)
    private String name;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected WorkspaceEntity() {}

    static WorkspaceEntity from(Workspace workspace) {
        var entity = new WorkspaceEntity();
        entity.id = workspace.id();
        entity.organizationId = workspace.organizationId();
        entity.createdAt = workspace.createdAt();
        entity.copyFrom(workspace);
        return entity;
    }

    void copyFrom(Workspace workspace) {
        name = workspace.name().value();
    }

    Workspace toDomain() {
        return Workspace.restore(id, organizationId, WorkspaceName.of(name), createdAt);
    }
}
