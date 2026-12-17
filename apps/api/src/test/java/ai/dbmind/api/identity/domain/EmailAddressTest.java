package ai.dbmind.api.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class EmailAddressTest {

    @Test
    void normalizesCaseAndWhitespace() {
        assertThat(EmailAddress.of("  Ann@Example.COM ").value()).isEqualTo("ann@example.com");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "ann", "ann@", "@example.com", "ann@example", "a b@example.com"})
    void rejectsInvalidAddresses(String raw) {
        assertThatThrownBy(() -> EmailAddress.of(raw))
                .isInstanceOf(InvalidEmailException.class)
                .extracting("code").isEqualTo("auth.invalid_email");
    }

    @Test
    void rejectsOverlongAddresses() {
        assertThatThrownBy(() -> EmailAddress.of("a".repeat(250) + "@x.io")).isInstanceOf(InvalidEmailException.class);
    }
}
