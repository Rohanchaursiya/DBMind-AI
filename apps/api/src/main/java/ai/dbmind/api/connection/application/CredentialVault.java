package ai.dbmind.api.connection.application;

import ai.dbmind.api.connection.domain.ConnectionSecret;
import ai.dbmind.api.connection.domain.SealedSecret;
import java.util.UUID;

/**
 * Port: encrypts connection secrets. A sealed secret is bound to its connection id and cannot be
 * opened for any other connection, so copying ciphertext between rows is useless.
 */
public interface CredentialVault {

    SealedSecret seal(UUID connectionId, ConnectionSecret secret);

    ConnectionSecret open(UUID connectionId, SealedSecret sealed);
}
