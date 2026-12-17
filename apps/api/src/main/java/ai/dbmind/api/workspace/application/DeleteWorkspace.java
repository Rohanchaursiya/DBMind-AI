package ai.dbmind.api.workspace.application;

import ai.dbmind.api.shared.audit.AuditEvent;
import ai.dbmind.api.shared.audit.AuditTrail;
import ai.dbmind.api.shared.security.CurrentUser;
import ai.dbmind.api.workspace.api.WorkspaceAccess;
import ai.dbmind.api.workspace.api.WorkspaceRole;
import ai.dbmind.api.workspace.domain.Workspace;
import ai.dbmind.api.workspace.domain.WorkspaceNotFoundException;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Deletes a workspace. Its memberships and (later) connections and data go with it. Owner only. */
@Service
public class DeleteWorkspace {

    private final Workspaces workspaces;
    private final WorkspaceAccess access;
    private final CurrentUser currentUser;
    private final AuditTrail auditTrail;

    DeleteWorkspace(Workspaces workspaces, WorkspaceAccess access, CurrentUser currentUser, AuditTrail auditTrail) {
        this.workspaces = workspaces;
        this.access = access;
        this.currentUser = currentUser;
        this.auditTrail = auditTrail;
    }

    @Transactional
    public void handle(UUID workspaceId) {
        access.require(workspaceId, WorkspaceRole.OWNER);
        Workspace workspace = workspaces.findById(workspaceId).orElseThrow(WorkspaceNotFoundException::new);
        // Recorded without a workspace id: the audit row must outlive the workspace.
        auditTrail.record(AuditEvent.action("workspace.deleted")
                .actor(currentUser.id())
                .target("workspace", workspaceId)
                .metadata(Map.of("name", workspace.name().value()))
                .build());
        workspaces.delete(workspaceId);
    }
}
