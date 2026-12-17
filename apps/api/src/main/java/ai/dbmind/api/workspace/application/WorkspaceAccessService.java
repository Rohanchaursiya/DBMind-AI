package ai.dbmind.api.workspace.application;

import ai.dbmind.api.shared.security.CurrentUser;
import ai.dbmind.api.workspace.api.WorkspaceAccess;
import ai.dbmind.api.workspace.api.WorkspaceRole;
import ai.dbmind.api.workspace.domain.InsufficientWorkspaceRoleException;
import ai.dbmind.api.workspace.domain.WorkspaceNotFoundException;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class WorkspaceAccessService implements WorkspaceAccess {

    private final Workspaces workspaces;
    private final CurrentUser currentUser;

    WorkspaceAccessService(Workspaces workspaces, CurrentUser currentUser) {
        this.workspaces = workspaces;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(readOnly = true)
    public WorkspaceRole require(UUID workspaceId, WorkspaceRole minimum) {
        WorkspaceRole role = workspaces.roleOf(workspaceId, currentUser.id())
                .orElseThrow(WorkspaceNotFoundException::new);
        if (!role.includes(minimum)) {
            throw new InsufficientWorkspaceRoleException(minimum);
        }
        return role;
    }
}
