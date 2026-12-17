package ai.dbmind.api.workspace.application;

import ai.dbmind.api.shared.audit.AuditEvent;
import ai.dbmind.api.shared.audit.AuditTrail;
import ai.dbmind.api.shared.id.IdGenerator;
import ai.dbmind.api.shared.security.CurrentUser;
import ai.dbmind.api.workspace.api.WorkspaceRole;
import ai.dbmind.api.workspace.domain.Organization;
import ai.dbmind.api.workspace.domain.Workspace;
import ai.dbmind.api.workspace.domain.WorkspaceName;
import ai.dbmind.api.workspace.domain.WorkspaceNameTakenException;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Creates a workspace in the caller's organization (created on their first workspace) and makes them owner. */
@Service
public class CreateWorkspace {

    private final Workspaces workspaces;
    private final Organizations organizations;
    private final CurrentUser currentUser;
    private final IdGenerator ids;
    private final Clock clock;
    private final AuditTrail auditTrail;

    CreateWorkspace(Workspaces workspaces, Organizations organizations, CurrentUser currentUser, IdGenerator ids,
            Clock clock, AuditTrail auditTrail) {
        this.workspaces = workspaces;
        this.organizations = organizations;
        this.currentUser = currentUser;
        this.ids = ids;
        this.clock = clock;
        this.auditTrail = auditTrail;
    }

    @Transactional
    public WorkspaceView handle(String rawName) {
        UUID userId = currentUser.id();
        Instant now = clock.instant();
        WorkspaceName name = WorkspaceName.of(rawName);

        Organization organization = organizations.findCreatedBy(userId).orElseGet(() -> {
            var created = new Organization(ids.newId(), name.value(), userId, now);
            organizations.add(created);
            return created;
        });
        if (workspaces.nameExists(organization.id(), name, null)) {
            throw new WorkspaceNameTakenException();
        }

        Workspace workspace = Workspace.create(ids.newId(), organization.id(), name, now);
        workspaces.add(workspace);
        workspaces.addMember(workspace.id(), userId, WorkspaceRole.OWNER);
        auditTrail.record(AuditEvent.action("workspace.created")
                .workspace(workspace.id())
                .actor(userId)
                .target("workspace", workspace.id())
                .build());
        return WorkspaceView.of(workspace, WorkspaceRole.OWNER);
    }
}
