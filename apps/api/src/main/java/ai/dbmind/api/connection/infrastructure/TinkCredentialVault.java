package ai.dbmind.api.connection.infrastructure;

import ai.dbmind.api.connection.application.CredentialVault;
import ai.dbmind.api.connection.domain.ConnectionSecret;
import ai.dbmind.api.connection.domain.SealedSecret;
import ai.dbmind.core.crypto.CredentialCipher;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.GeneralSecurityException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * AES-256-GCM through Tink ({@link CredentialCipher}), with the connection id as associated data.
 * In production the keyset file comes from a secret store (and will be wrapped by AWS KMS).
 */
@Component
class TinkCredentialVault implements CredentialVault {

    private static final Logger log = LoggerFactory.getLogger(TinkCredentialVault.class);
    private static final char PASSWORD = 'P';
    private static final char CONNECTION_STRING = 'C';

    private final CredentialCipher cipher;

    TinkCredentialVault(CredentialProperties properties) throws IOException, GeneralSecurityException {
        this.cipher = loadCipher(properties);
    }

    @Override
    public SealedSecret seal(UUID connectionId, ConnectionSecret secret) {
        char kind = switch (secret) {
            case ConnectionSecret.Password password -> PASSWORD;
            case ConnectionSecret.ConnectionString connectionString -> CONNECTION_STRING;
        };
        byte[] plaintext = (kind + secret.value()).getBytes(StandardCharsets.UTF_8);
        try {
            return new SealedSecret(cipher.encrypt(plaintext, connectionId.toString()));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not encrypt a connection secret", e);
        }
    }

    @Override
    public ConnectionSecret open(UUID connectionId, SealedSecret sealed) {
        String plaintext;
        try {
            plaintext = new String(cipher.decrypt(sealed.ciphertext(), connectionId.toString()), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not decrypt the secret of connection " + connectionId, e);
        }
        String value = plaintext.substring(1);
        return switch (plaintext.charAt(0)) {
            case PASSWORD -> new ConnectionSecret.Password(value);
            case CONNECTION_STRING -> new ConnectionSecret.ConnectionString(value);
            default -> throw new IllegalStateException("Unknown secret kind for connection " + connectionId);
        };
    }

    private static CredentialCipher loadCipher(CredentialProperties properties)
            throws IOException, GeneralSecurityException {
        var path = properties.keysetPath();
        if (path == null) {
            throw new IllegalStateException("Set dbmind.credentials.keyset-path (CREDENTIALS_KEYSET_PATH).");
        }
        if (Files.notExists(path)) {
            if (!properties.createIfMissing()) {
                throw new IllegalStateException("Credential keyset not found at " + path
                        + ". Provide it, or set dbmind.credentials.create-if-missing=true in development.");
            }
            log.warn("Creating a new credential keyset at {} (development only; keep this file safe)", path);
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }
            Files.writeString(path, CredentialCipher.generateDevKeysetJson(), StandardCharsets.UTF_8);
            try {
                Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rw-------"));
            } catch (UnsupportedOperationException ignored) {
                // not a POSIX file system
            }
        }
        return CredentialCipher.fromKeysetFile(path);
    }
}
