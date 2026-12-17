package ai.dbmind.api.workspace.application;

import ai.dbmind.api.workspace.api.WorkspaceRole;
import ai.dbmind.api.workspace.domain.Workspace;
import ai.dbmind.api.workspace.domain.WorkspaceName;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port: workspaces and their memberships. */
public interface Workspaces {

    void add(Workspace workspace);

    void update(Workspace workspace);

    void delete(UUID workspaceId);

    Optional<Workspace> findById(UUID workspaceId);

    boolean nameExists(UUID organizationId, WorkspaceName name, UUID excludingWorkspaceId);

    void addMember(UUID workspaceId, UUID userId, WorkspaceRole role);

    Optional<WorkspaceRole> roleOf(UUID workspaceId, UUID userId);

    /** The user's workspaces with their role in each, oldest first. */
    List<Membership> forUser(UUID userId);

    record Membership(Workspace workspace, WorkspaceRole role) {}
}
