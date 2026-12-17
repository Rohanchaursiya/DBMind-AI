package ai.dbmind.api.workspace.application;

import ai.dbmind.api.shared.security.CurrentUser;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ListMyWorkspaces {

    private final Workspaces workspaces;
    private final CurrentUser currentUser;

    ListMyWorkspaces(Workspaces workspaces, CurrentUser currentUser) {
        this.workspaces = workspaces;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<WorkspaceView> handle() {
        return workspaces.forUser(currentUser.id()).stream()
                .map(membership -> WorkspaceView.of(membership.workspace(), membership.role()))
                .toList();
    }
}
