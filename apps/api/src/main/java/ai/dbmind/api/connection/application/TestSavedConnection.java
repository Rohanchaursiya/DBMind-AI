package ai.dbmind.api.connection.application;

import ai.dbmind.api.connection.domain.ConnectionNotFoundException;
import ai.dbmind.api.connection.domain.DatabaseConnection;
import ai.dbmind.api.connection.domain.TestOutcome;
import ai.dbmind.api.shared.audit.AuditEvent;
import ai.dbmind.api.shared.audit.AuditTrail;
import ai.dbmind.api.shared.security.CurrentUser;
import ai.dbmind.api.workspace.api.WorkspaceAccess;
import ai.dbmind.api.workspace.api.WorkspaceRole;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Tests a saved connection and records the outcome on it. Members may run it: it reveals nothing
 * secret. The test itself runs outside any transaction; only the result is written in one.
 */
@Service
public class TestSavedConnection {

    private final Connections connections;
    private final CredentialVault vault;
    private final ConnectionTester tester;
    private final WorkspaceAccess access;
    private final CurrentUser currentUser;
    private final AuditTrail auditTrail;
    private final TransactionTemplate transaction;

    TestSavedConnection(Connections connections, CredentialVault vault, ConnectionTester tester,
            WorkspaceAccess access, CurrentUser currentUser, AuditTrail auditTrail, TransactionTemplate transaction) {
        this.connections = connections;
        this.vault = vault;
        this.tester = tester;
        this.access = access;
        this.currentUser = currentUser;
        this.auditTrail = auditTrail;
        this.transaction = transaction;
    }

    public TestOutcome handle(UUID workspaceId, UUID connectionId) {
        access.require(workspaceId, WorkspaceRole.MEMBER);
        DatabaseConnection connection = connections.find(workspaceId, connectionId)
                .orElseThrow(ConnectionNotFoundException::new);

        TestOutcome outcome = tester.test(connection.endpoint(), vault.open(connectionId, connection.secret()));

        transaction.executeWithoutResult(status -> {
            // Re-read: the connection may have changed (or been deleted) while the test ran.
            connections.find(workspaceId, connectionId).ifPresent(current -> {
                if (current.endpoint().equals(connection.endpoint()) && current.secret().equals(connection.secret())) {
                    current.recordTest(outcome);
                    connections.update(current);
                }
            });
            auditTrail.record(AuditEvent.action("connection.tested")
                    .workspace(workspaceId)
                    .actor(currentUser.id())
                    .target("connection", connectionId)
                    .metadata(Map.of("ok", outcome.ok()))
                    .build());
        });
        return outcome;
    }
}
