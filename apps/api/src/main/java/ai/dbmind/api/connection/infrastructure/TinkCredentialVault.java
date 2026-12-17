package ai.dbmind.api.connection.infrastructure;

import ai.dbmind.api.connection.application.CredentialVault;
import ai.dbmind.api.connection.domain.ConnectionSecret;
import ai.dbmind.api.connection.domain.SealedSecret;
import ai.dbmind.core.crypto.CredentialCipher;
import ai.dbmind.core.crypto.SecretCodec;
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

    private final CredentialCipher cipher;

    TinkCredentialVault(CredentialProperties properties) throws IOException, GeneralSecurityException {
        this.cipher = loadCipher(properties);
    }

    @Override
    public SealedSecret seal(UUID connectionId, ConnectionSecret secret) {
        SecretCodec.Kind kind = switch (secret) {
            case ConnectionSecret.Password password -> SecretCodec.Kind.PASSWORD;
            case ConnectionSecret.ConnectionString connectionString -> SecretCodec.Kind.CONNECTION_STRING;
        };
        byte[] plaintext = SecretCodec.encode(new SecretCodec.Secret(kind, secret.value()))
                .getBytes(StandardCharsets.UTF_8);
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
        SecretCodec.Secret decoded = SecretCodec.decode(plaintext);
        return switch (decoded.kind()) {
            case PASSWORD -> new ConnectionSecret.Password(decoded.value());
            case CONNECTION_STRING -> new ConnectionSecret.ConnectionString(decoded.value());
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
