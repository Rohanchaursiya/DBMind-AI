package ai.dbmind.api.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class UserTest {

    @Test
    void newUsersAreUnverifiedWithTrimmedName() {
        User user = User.register(UUID.randomUUID(), EmailAddress.of("ann@example.com"), "  Ann  ", "{argon2}h",
                Instant.EPOCH);

        assertThat(user.displayName()).isEqualTo("Ann");
        assertThat(user.isEmailVerified()).isFalse();
    }

    @Test
    void rejectsBlankDisplayName() {
        assertThatThrownBy(() -> User.register(UUID.randomUUID(), EmailAddress.of("ann@example.com"), "   ", "h",
                Instant.EPOCH)).isInstanceOf(InvalidDisplayNameException.class);
    }

    @Test
    void verificationIsIdempotent() {
        User user = User.register(UUID.randomUUID(), EmailAddress.of("ann@example.com"), "Ann", "h", Instant.EPOCH);

        user.markEmailVerified();
        user.markEmailVerified();

        assertThat(user.isEmailVerified()).isTrue();
    }
}
