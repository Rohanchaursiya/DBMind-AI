package ai.dbmind.core.crypto;

import com.google.crypto.tink.Aead;
import com.google.crypto.tink.InsecureSecretKeyAccess;
import com.google.crypto.tink.KeysetHandle;
import com.google.crypto.tink.RegistryConfiguration;
import com.google.crypto.tink.TinkJsonProtoKeysetFormat;
import com.google.crypto.tink.aead.AeadConfig;
import com.google.crypto.tink.aead.PredefinedAeadParameters;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;

/**
 * Encrypts customer database credentials with AES-256-GCM (Tink AEAD).
 *
 * <p>The associated data binds each ciphertext to its connection id, so a ciphertext copied onto
 * another connection row will not decrypt. Local dev reads a keyset file; in AWS the keyset is
 * wrapped by a KMS key (envelope encryption), added when deployment lands.
 */
public final class CredentialCipher {

    static {
        try {
            AeadConfig.register();
        } catch (GeneralSecurityException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private final Aead aead;

    private CredentialCipher(KeysetHandle keyset) throws GeneralSecurityException {
        this.aead = keyset.getPrimitive(RegistryConfiguration.get(), Aead.class);
    }

    public static CredentialCipher fromKeysetFile(Path path) throws IOException, GeneralSecurityException {
        return fromKeysetJson(Files.readString(path, StandardCharsets.UTF_8));
    }

    public static CredentialCipher fromKeysetJson(String json) throws GeneralSecurityException {
        return new CredentialCipher(
                TinkJsonProtoKeysetFormat.parseKeyset(json, RegistryConfiguration.get(), InsecureSecretKeyAccess.get()));
    }

    /** Creates a fresh keyset for local development. */
    public static String generateDevKeysetJson() throws GeneralSecurityException {
        KeysetHandle handle = KeysetHandle.generateNew(PredefinedAeadParameters.AES256_GCM, RegistryConfiguration.get());
        return TinkJsonProtoKeysetFormat.serializeKeyset(handle, RegistryConfiguration.get(), InsecureSecretKeyAccess.get());
    }

    static CredentialCipher forTesting() throws GeneralSecurityException {
        return new CredentialCipher(KeysetHandle.generateNew(PredefinedAeadParameters.AES256_GCM, RegistryConfiguration.get()));
    }

    public byte[] encrypt(byte[] plaintext, String connectionId) throws GeneralSecurityException {
        return aead.encrypt(plaintext, connectionId.getBytes(StandardCharsets.UTF_8));
    }

    public byte[] decrypt(byte[] ciphertext, String connectionId) throws GeneralSecurityException {
        return aead.decrypt(ciphertext, connectionId.getBytes(StandardCharsets.UTF_8));
    }
}
