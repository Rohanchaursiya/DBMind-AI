package ai.dbmind.api.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EmailVerificationTokenTest {

    private final Instant issuedAt = Instant.parse("2026-12-17T10:00:00Z");
    private final EmailVerificationToken token =
            EmailVerificationToken.issue(UUID.randomUUID(), UUID.randomUUID(), "hash", issuedAt, Duration.ofHours(24));

    @Test
    void canBeUsedOnceBeforeExpiry() {
        token.consume(issuedAt.plusSeconds(60));

        assertThat(token.usedAt()).isEqualTo(issuedAt.plusSeconds(60));
        assertThatThrownBy(() -> token.consume(issuedAt.plusSeconds(120)))
                .isInstanceOf(InvalidVerificationTokenException.class);
    }

    @Test
    void expiresAfterItsLifetime() {
        assertThatThrownBy(() -> token.consume(issuedAt.plus(Duration.ofHours(24))))
                .isInstanceOf(InvalidVerificationTokenException.class);
    }
}
