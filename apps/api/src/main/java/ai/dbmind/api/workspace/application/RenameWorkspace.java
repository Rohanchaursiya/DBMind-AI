package ai.dbmind.api.workspace.application;

import ai.dbmind.api.shared.audit.AuditEvent;
import ai.dbmind.api.shared.audit.AuditTrail;
import ai.dbmind.api.shared.security.CurrentUser;
import ai.dbmind.api.workspace.api.WorkspaceAccess;
import ai.dbmind.api.workspace.api.WorkspaceRole;
import ai.dbmind.api.workspace.domain.Workspace;
import ai.dbmind.api.workspace.domain.WorkspaceName;
import ai.dbmind.api.workspace.domain.WorkspaceNameTakenException;
import ai.dbmind.api.workspace.domain.WorkspaceNotFoundException;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RenameWorkspace {

    private final Workspaces workspaces;
    private final WorkspaceAccess access;
    private final CurrentUser currentUser;
    private final AuditTrail auditTrail;

    RenameWorkspace(Workspaces workspaces, WorkspaceAccess access, CurrentUser currentUser, AuditTrail auditTrail) {
        this.workspaces = workspaces;
        this.access = access;
        this.currentUser = currentUser;
        this.auditTrail = auditTrail;
    }

    @Transactional
    public WorkspaceView handle(UUID workspaceId, String rawName) {
        WorkspaceRole role = access.require(workspaceId, WorkspaceRole.ADMIN);
        Workspace workspace = workspaces.findById(workspaceId).orElseThrow(WorkspaceNotFoundException::new);
        WorkspaceName newName = WorkspaceName.of(rawName);
        if (workspaces.nameExists(workspace.organizationId(), newName, workspaceId)) {
            throw new WorkspaceNameTakenException();
        }

        String oldName = workspace.name().value();
        workspace.rename(newName);
        workspaces.update(workspace);
        auditTrail.record(AuditEvent.action("workspace.renamed")
                .workspace(workspaceId)
                .actor(currentUser.id())
                .target("workspace", workspaceId)
                .metadata(Map.of("from", oldName, "to", newName.value()))
                .build());
        return WorkspaceView.of(workspace, role);
    }
}
