package ai.dbmind.api.connection.application;

import ai.dbmind.api.connection.domain.ConnectionEvents.ConnectionDeleted;
import ai.dbmind.api.connection.domain.ConnectionNotFoundException;
import ai.dbmind.api.connection.domain.DatabaseConnection;
import ai.dbmind.api.shared.audit.AuditEvent;
import ai.dbmind.api.shared.audit.AuditTrail;
import ai.dbmind.api.shared.security.CurrentUser;
import ai.dbmind.api.workspace.api.WorkspaceAccess;
import ai.dbmind.api.workspace.api.WorkspaceRole;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeleteConnection {

    private final Connections connections;
    private final WorkspaceAccess access;
    private final CurrentUser currentUser;
    private final ApplicationEventPublisher events;
    private final AuditTrail auditTrail;

    DeleteConnection(Connections connections, WorkspaceAccess access, CurrentUser currentUser,
            ApplicationEventPublisher events, AuditTrail auditTrail) {
        this.connections = connections;
        this.access = access;
        this.currentUser = currentUser;
        this.events = events;
        this.auditTrail = auditTrail;
    }

    @Transactional
    public void handle(UUID workspaceId, UUID connectionId) {
        access.require(workspaceId, WorkspaceRole.ADMIN);
        DatabaseConnection connection = connections.find(workspaceId, connectionId)
                .orElseThrow(ConnectionNotFoundException::new);
        connections.delete(connection);
        auditTrail.record(AuditEvent.action("connection.deleted")
                .workspace(workspaceId)
                .actor(currentUser.id())
                .target("connection", connectionId)
                .metadata(Map.of("name", connection.name().value()))
                .build());
        events.publishEvent(new ConnectionDeleted(workspaceId, connectionId));
    }
}
