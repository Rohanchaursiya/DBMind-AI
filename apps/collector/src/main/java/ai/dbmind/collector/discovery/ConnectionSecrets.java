package ai.dbmind.collector.discovery;

import ai.dbmind.collector.config.CollectorProperties;
import ai.dbmind.core.crypto.CredentialCipher;
import ai.dbmind.core.crypto.SecretCodec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.GeneralSecurityException;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Decrypts connection secrets with the API's keyset. Loaded lazily: on a fresh installation the API
 * creates the keyset on its first start, which may be after the collector starts.
 */
@Component
class ConnectionSecrets {

    private final CollectorProperties properties;
    private volatile CredentialCipher cipher;

    ConnectionSecrets(CollectorProperties properties) {
        this.properties = properties;
    }

    /** False until the keyset exists; the worker does not take runs before then. */
    boolean ready() {
        return cipher != null || Files.exists(properties.credentialsKeysetPath());
    }

    SecretCodec.Secret open(UUID connectionId, byte[] ciphertext) {
        try {
            byte[] plaintext = cipher().decrypt(ciphertext, connectionId.toString());
            return SecretCodec.decode(new String(plaintext, StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("The connection's secret could not be decrypted", e);
        }
    }

    private CredentialCipher cipher() {
        if (cipher == null) {
            synchronized (this) {
                if (cipher == null) {
                    try {
                        cipher = CredentialCipher.fromKeysetFile(properties.credentialsKeysetPath());
                    } catch (IOException | GeneralSecurityException e) {
                        throw new IllegalStateException("Credential keyset not readable", e);
                    }
                }
            }
        }
        return cipher;
    }
}
