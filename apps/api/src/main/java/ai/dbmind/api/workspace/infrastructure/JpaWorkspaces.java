package ai.dbmind.api.workspace.infrastructure;

import ai.dbmind.api.workspace.api.WorkspaceRole;
import ai.dbmind.api.workspace.application.Workspaces;
import ai.dbmind.api.workspace.domain.Workspace;
import ai.dbmind.api.workspace.domain.WorkspaceName;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class JpaWorkspaces implements Workspaces {

    private final WorkspaceJpaRepository workspaces;
    private final WorkspaceMemberJpaRepository members;
    private final EntityManager entityManager;
    private final Clock clock;

    JpaWorkspaces(WorkspaceJpaRepository workspaces, WorkspaceMemberJpaRepository members,
            EntityManager entityManager, Clock clock) {
        this.workspaces = workspaces;
        this.members = members;
        this.entityManager = entityManager;
        this.clock = clock;
    }

    @Override
    public void add(Workspace workspace) {
        entityManager.persist(WorkspaceEntity.from(workspace));
    }

    @Override
    public void update(Workspace workspace) {
        workspaces.findById(workspace.id())
                .orElseThrow(() -> new IllegalStateException("Workspace does not exist: " + workspace.id()))
                .copyFrom(workspace);
    }

    @Override
    public void delete(UUID workspaceId) {
        // Members and (later) connections go with it through ON DELETE CASCADE.
        workspaces.deleteById(workspaceId);
    }

    @Override
    public Optional<Workspace> findById(UUID workspaceId) {
        return workspaces.findById(workspaceId).map(WorkspaceEntity::toDomain);
    }

    @Override
    public boolean nameExists(UUID organizationId, WorkspaceName name, UUID excludingWorkspaceId) {
        return workspaces.nameExists(organizationId, name.value(), excludingWorkspaceId);
    }

    @Override
    public void addMember(UUID workspaceId, UUID userId, WorkspaceRole role) {
        entityManager.persist(new WorkspaceMemberEntity(workspaceId, userId, role, clock.instant()));
    }

    @Override
    public Optional<WorkspaceRole> roleOf(UUID workspaceId, UUID userId) {
        return members.findById(new WorkspaceMemberEntity.Key(workspaceId, userId))
                .map(WorkspaceMemberEntity::role);
    }

    @Override
    public List<Membership> forUser(UUID userId) {
        return workspaces.findWithRoleByUser(userId).stream()
                .map(row -> new Membership(((WorkspaceEntity) row[0]).toDomain(),
                        ((WorkspaceMemberEntity) row[1]).role()))
                .toList();
    }
}
