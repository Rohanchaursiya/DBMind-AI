package ai.dbmind.api.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RefreshTokenTest {

    private final Instant now = Instant.parse("2026-12-17T10:00:00Z");
    private final RefreshToken token =
            RefreshToken.issue(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "hash", now, Duration.ofDays(14));

    @Test
    void expiresAfterItsLifetime() {
        assertThat(token.isExpired(now.plus(Duration.ofDays(14)).minusSeconds(1))).isFalse();
        assertThat(token.isExpired(now.plus(Duration.ofDays(14)))).isTrue();
    }

    @Test
    void revokingKeepsTheFirstRevocationTime() {
        token.revoke(now.plusSeconds(10));
        token.revoke(now.plusSeconds(20));

        assertThat(token.isRevoked()).isTrue();
        assertThat(token.revokedAt()).isEqualTo(now.plusSeconds(10));
    }
}
