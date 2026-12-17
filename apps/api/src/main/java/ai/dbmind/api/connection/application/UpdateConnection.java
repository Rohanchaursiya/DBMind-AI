package ai.dbmind.api.connection.application;

import ai.dbmind.api.connection.domain.ConnectionEvents.ConnectionReconfigured;
import ai.dbmind.api.connection.domain.ConnectionName;
import ai.dbmind.api.connection.domain.ConnectionNameTakenException;
import ai.dbmind.api.connection.domain.ConnectionNotFoundException;
import ai.dbmind.api.connection.domain.DatabaseConnection;
import ai.dbmind.api.connection.domain.Endpoint;
import ai.dbmind.api.connection.domain.SealedSecret;
import ai.dbmind.api.shared.audit.AuditEvent;
import ai.dbmind.api.shared.audit.AuditTrail;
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

/** Replaces a connection's settings. An omitted secret keeps the current one (credential rotation is optional). */
@Service
public class UpdateConnection {

    private final Connections connections;
    private final CredentialVault vault;
    private final WorkspaceAccess access;
    private final CurrentUser currentUser;
    private final Clock clock;
    private final ApplicationEventPublisher events;
    private final AuditTrail auditTrail;

    UpdateConnection(Connections connections, CredentialVault vault, WorkspaceAccess access, CurrentUser currentUser,
            Clock clock, ApplicationEventPublisher events, AuditTrail auditTrail) {
        this.connections = connections;
        this.vault = vault;
        this.access = access;
        this.currentUser = currentUser;
        this.clock = clock;
        this.events = events;
        this.auditTrail = auditTrail;
    }

    @Transactional
    public DatabaseConnection handle(UUID workspaceId, UUID connectionId, ConnectionDetails details) {
        access.require(workspaceId, WorkspaceRole.ADMIN);
        DatabaseConnection connection = connections.find(workspaceId, connectionId)
                .orElseThrow(ConnectionNotFoundException::new);
        ConnectionName name = details.validName();
        if (connections.nameExists(workspaceId, name, connectionId)) {
            throw new ConnectionNameTakenException();
        }

        Instant now = clock.instant();
        connection.relabel(name, details.environment(), details.validTags(), now);
        Endpoint endpoint = details.settings().endpoint(Optional.of(connection.endpoint()));
        SecretResolution.requireSameServerForStoredSecret(connection, endpoint, details.settings().secret());
        boolean secretChanged = details.settings().secret().isPresent();
        SealedSecret secret = details.settings().secret()
                .map(newSecret -> vault.seal(connectionId, newSecret))
                .orElse(connection.secret());
        boolean reconfigured = connection.reconfigure(endpoint, secret, now);
        connections.update(connection);

        auditTrail.record(AuditEvent.action("connection.updated")
                .workspace(workspaceId)
                .actor(currentUser.id())
                .target("connection", connectionId)
                .metadata(Map.of("reconfigured", reconfigured, "credentialsChanged", secretChanged))
                .build());
        if (reconfigured) {
            events.publishEvent(new ConnectionReconfigured(workspaceId, connectionId));
        }
        return connection;
    }
}
