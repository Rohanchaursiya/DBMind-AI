package ai.dbmind.api.connection.application;

import ai.dbmind.api.connection.domain.ConnectionSecret;
import ai.dbmind.api.connection.domain.DatabaseConnection;
import ai.dbmind.api.connection.domain.Endpoint;
import ai.dbmind.api.connection.domain.SecretReentryRequiredException;
import java.util.Optional;

/** Decides which secret to use when the user did not type a new one. */
final class SecretResolution {

    private SecretResolution() {}

    /**
     * The stored secret may stand in for an omitted one only while the connection still points at
     * the same server. Otherwise whoever edits the connection could send it to a server they control.
     */
    static void requireSameServerForStoredSecret(DatabaseConnection existing, Endpoint newEndpoint,
            Optional<ConnectionSecret> submitted) {
        if (submitted.isEmpty() && !newEndpoint.sameServerAs(existing.endpoint())) {
            throw new SecretReentryRequiredException();
        }
    }
}
