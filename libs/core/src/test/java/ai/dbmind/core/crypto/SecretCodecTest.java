package ai.dbmind.core.crypto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.dbmind.core.crypto.SecretCodec.Kind;
import ai.dbmind.core.crypto.SecretCodec.Secret;
import org.junit.jupiter.api.Test;

class SecretCodecTest {

    @Test
    void roundTripsBothKinds() {
        for (Kind kind : Kind.values()) {
            var secret = new Secret(kind, "va:lue@with/odd chars");
            assertThat(SecretCodec.decode(SecretCodec.encode(secret))).isEqualTo(secret);
        }
    }

    @Test
    void neverPrintsTheValue() {
        assertThat(new Secret(Kind.PASSWORD, "hunter2").toString()).doesNotContain("hunter2");
    }

    @Test
    void rejectsUnknownFormats() {
        assertThatThrownBy(() -> SecretCodec.decode("Xvalue")).isInstanceOf(IllegalArgumentException.class);
    }
}
