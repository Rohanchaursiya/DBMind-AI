package ai.dbmind.api.workspace.infrastructure;

import ai.dbmind.api.workspace.api.WorkspaceRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "workspace_members")
@IdClass(WorkspaceMemberEntity.Key.class)
class WorkspaceMemberEntity {

    @Id
    @Column(name = "workspace_id")
    private UUID workspaceId;

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WorkspaceRole role;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected WorkspaceMemberEntity() {}

    WorkspaceMemberEntity(UUID workspaceId, UUID userId, WorkspaceRole role, Instant createdAt) {
        this.workspaceId = workspaceId;
        this.userId = userId;
        this.role = role;
        this.createdAt = createdAt;
    }

    WorkspaceRole role() {
        return role;
    }

    record Key(UUID workspaceId, UUID userId) implements Serializable {

        Key() {
            this(null, null);
        }
    }
}
