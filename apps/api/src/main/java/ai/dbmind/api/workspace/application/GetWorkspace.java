package ai.dbmind.api.workspace.application;

import ai.dbmind.api.workspace.api.WorkspaceAccess;
import ai.dbmind.api.workspace.api.WorkspaceRole;
import ai.dbmind.api.workspace.domain.WorkspaceNotFoundException;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetWorkspace {

    private final Workspaces workspaces;
    private final WorkspaceAccess access;

    GetWorkspace(Workspaces workspaces, WorkspaceAccess access) {
        this.workspaces = workspaces;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public WorkspaceView handle(UUID workspaceId) {
        WorkspaceRole role = access.require(workspaceId, WorkspaceRole.VIEWER);
        return workspaces.findById(workspaceId)
                .map(workspace -> WorkspaceView.of(workspace, role))
                .orElseThrow(WorkspaceNotFoundException::new);
    }
}
