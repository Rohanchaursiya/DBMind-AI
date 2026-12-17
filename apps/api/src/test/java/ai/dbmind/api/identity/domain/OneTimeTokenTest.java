package ai.dbmind.api.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OneTimeTokenTest {

    private final Instant issuedAt = Instant.parse("2026-12-17T10:00:00Z");
    private final OneTimeToken token = OneTimeToken.issue(UUID.randomUUID(), UUID.randomUUID(),
            TokenPurpose.PASSWORD_RESET, "hash", issuedAt, Duration.ofHours(1));

    @Test
    void usableOnlyForItsPurposeBeforeExpiry() {
        assertThat(token.isUsableFor(TokenPurpose.PASSWORD_RESET, issuedAt.plusSeconds(60))).isTrue();
        assertThat(token.isUsableFor(TokenPurpose.EMAIL_VERIFICATION, issuedAt.plusSeconds(60))).isFalse();
        assertThat(token.isUsableFor(TokenPurpose.PASSWORD_RESET, issuedAt.plus(Duration.ofHours(1)))).isFalse();
    }

    @Test
    void canBeUsedOnce() {
        token.markUsed(issuedAt.plusSeconds(60));

        assertThat(token.isUsableFor(TokenPurpose.PASSWORD_RESET, issuedAt.plusSeconds(61))).isFalse();
        assertThatThrownBy(() -> token.markUsed(issuedAt.plusSeconds(62))).isInstanceOf(IllegalStateException.class);
    }
}
