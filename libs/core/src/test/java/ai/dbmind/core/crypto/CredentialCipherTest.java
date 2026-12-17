package ai.dbmind.core.crypto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import org.junit.jupiter.api.Test;

class CredentialCipherTest {

    @Test
    void roundTrips() throws Exception {
        var cipher = CredentialCipher.forTesting();
        byte[] secret = "p@ssw0rd".getBytes(StandardCharsets.UTF_8);

        byte[] encrypted = cipher.encrypt(secret, "conn-1");

        assertThat(encrypted).isNotEqualTo(secret);
        assertThat(cipher.decrypt(encrypted, "conn-1")).isEqualTo(secret);
    }

    @Test
    void ciphertextIsBoundToItsConnection() throws Exception {
        var cipher = CredentialCipher.forTesting();
        byte[] encrypted = cipher.encrypt("p@ssw0rd".getBytes(StandardCharsets.UTF_8), "conn-1");

        assertThatThrownBy(() -> cipher.decrypt(encrypted, "conn-2"))
                .isInstanceOf(GeneralSecurityException.class);
    }
}
