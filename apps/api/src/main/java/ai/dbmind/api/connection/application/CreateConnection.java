package ai.dbmind.api.connection.application;

import ai.dbmind.api.connection.domain.ConnectionEvents.ConnectionCreated;
import ai.dbmind.api.connection.domain.ConnectionName;
import ai.dbmind.api.connection.domain.ConnectionNameTakenException;
import ai.dbmind.api.connection.domain.ConnectionSecret;
import ai.dbmind.api.connection.domain.DatabaseConnection;
import ai.dbmind.api.connection.domain.Endpoint;
import ai.dbmind.api.connection.domain.SecretRequiredException;
import ai.dbmind.api.shared.audit.AuditEvent;
import ai.dbmind.api.shared.audit.AuditTrail;
import ai.dbmind.api.shared.id.IdGenerator;
import ai.dbmind.api.shared.security.CurrentUser;
import ai.dbmind.api.workspace.api.WorkspaceAccess;
import ai.dbmind.api.workspace.api.WorkspaceRole;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreateConnection {

    private final Connections connections;
    private final CredentialVault vault;
    private final WorkspaceAccess access;
    private final CurrentUser currentUser;
    private final IdGenerator ids;
    private final Clock clock;
    private final ApplicationEventPublisher events;
    private final AuditTrail auditTrail;

    CreateConnection(Connections connections, CredentialVault vault, WorkspaceAccess access, CurrentUser currentUser,
            IdGenerator ids, Clock clock, ApplicationEventPublisher events, AuditTrail auditTrail) {
        this.connections = connections;
        this.vault = vault;
        this.access = access;
        this.currentUser = currentUser;
        this.ids = ids;
        this.clock = clock;
        this.events = events;
        this.auditTrail = auditTrail;
    }

    @Transactional
    public DatabaseConnection handle(UUID workspaceId, ConnectionDetails details) {
        access.require(workspaceId, WorkspaceRole.ADMIN);
        ConnectionName name = details.validName();
        if (connections.nameExists(workspaceId, name, null)) {
            throw new ConnectionNameTakenException();
        }
        ConnectionSecret secret = details.settings().secret().orElseThrow(SecretRequiredException::new);
        Endpoint endpoint = details.settings().endpoint(Optional.empty());

        UUID id = ids.newId();
        Instant now = clock.instant();
        DatabaseConnection connection = DatabaseConnection.create(id, workspaceId, name, details.environment(),
                details.validTags(), endpoint, vault.seal(id, secret), now);
        connections.add(connection);

        auditTrail.record(AuditEvent.action("connection.created")
                .workspace(workspaceId)
                .actor(currentUser.id())
                .target("connection", id)
                .metadata(Map.of("type", endpoint.kind().name(), "environment", details.environment().name()))
                .build());
        events.publishEvent(new ConnectionCreated(workspaceId, id));
        return connection;
    }
}
