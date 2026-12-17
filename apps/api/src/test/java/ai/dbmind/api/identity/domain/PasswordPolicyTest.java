package ai.dbmind.api.identity.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class PasswordPolicyTest {

    private final EmailAddress email = EmailAddress.of("ann.lee@example.com");

    @Test
    void acceptsALongPassphrase() {
        assertThatCode(() -> PasswordPolicy.check("correct horse battery", email)).doesNotThrowAnyException();
    }

    @Test
    void rejectsShortAndOverlongPasswords() {
        assertThatThrownBy(() -> PasswordPolicy.check("short", email)).isInstanceOf(WeakPasswordException.class);
        assertThatThrownBy(() -> PasswordPolicy.check("x".repeat(129), email))
                .isInstanceOf(WeakPasswordException.class);
    }

    @Test
    void rejectsPasswordsContainingTheEmail() {
        assertThatThrownBy(() -> PasswordPolicy.check("Ann.Lee2026!!", email))
                .isInstanceOf(WeakPasswordException.class)
                .hasMessageContaining("email");
    }
}
