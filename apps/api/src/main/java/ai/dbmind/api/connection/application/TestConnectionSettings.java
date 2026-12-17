package ai.dbmind.api.connection.application;

import ai.dbmind.api.connection.domain.ConnectionNotFoundException;
import ai.dbmind.api.connection.domain.ConnectionSecret;
import ai.dbmind.api.connection.domain.DatabaseConnection;
import ai.dbmind.api.connection.domain.Endpoint;
import ai.dbmind.api.connection.domain.SecretRequiredException;
import ai.dbmind.api.connection.domain.TestOutcome;
import ai.dbmind.api.workspace.api.WorkspaceAccess;
import ai.dbmind.api.workspace.api.WorkspaceRole;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Tries settings from the form before they are saved. Admin only: it connects with credentials.
 * Not transactional on purpose: a test can take seconds and must not hold a database connection.
 */
@Service
public class TestConnectionSettings {

    private final Connections connections;
    private final CredentialVault vault;
    private final ConnectionTester tester;
    private final WorkspaceAccess access;

    TestConnectionSettings(Connections connections, CredentialVault vault, ConnectionTester tester,
            WorkspaceAccess access) {
        this.connections = connections;
        this.vault = vault;
        this.tester = tester;
        this.access = access;
    }

    /** @param savedConnectionId set when editing, so an omitted secret can fall back to the stored one */
    public TestOutcome handle(UUID workspaceId, ConnectionDetails.Settings settings, Optional<UUID> savedConnectionId) {
        access.require(workspaceId, WorkspaceRole.ADMIN);
        Optional<DatabaseConnection> saved = savedConnectionId.map(id -> connections.find(workspaceId, id)
                .orElseThrow(ConnectionNotFoundException::new));

        Endpoint endpoint = settings.endpoint(saved.map(DatabaseConnection::endpoint));
        Optional<ConnectionSecret> submitted = settings.secret();
        ConnectionSecret secret;
        if (submitted.isPresent()) {
            secret = submitted.get();
        } else {
            DatabaseConnection existing = saved.orElseThrow(SecretRequiredException::new);
            SecretResolution.requireSameServerForStoredSecret(existing, endpoint, submitted);
            secret = vault.open(existing.id(), existing.secret());
        }
        return tester.test(endpoint, secret);
    }
}
