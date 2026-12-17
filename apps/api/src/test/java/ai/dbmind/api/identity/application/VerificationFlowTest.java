package ai.dbmind.api.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.dbmind.api.identity.application.Fakes.InMemoryTokens;
import ai.dbmind.api.identity.application.Fakes.InMemoryUsers;
import ai.dbmind.api.identity.application.Fakes.RecordingAuditTrail;
import ai.dbmind.api.identity.application.Fakes.RecordingEmailSender;
import ai.dbmind.api.identity.domain.EmailAddress;
import ai.dbmind.api.identity.domain.InvalidVerificationTokenException;
import ai.dbmind.api.identity.domain.User;
import ai.dbmind.api.shared.id.UuidV7Generator;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** AccountMailer and VerifyEmail together: send a link, then follow it. */
class VerificationFlowTest {

    private static final Pattern TOKEN = Pattern.compile("token=([A-Za-z0-9_-]+)");

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-17T10:00:00Z"));
    private final InMemoryUsers users = new InMemoryUsers();
    private final InMemoryTokens tokens = new InMemoryTokens();
    private final RecordingEmailSender mail = new RecordingEmailSender();
    private final SecureTokens secureTokens = new SecureTokens();
    private final IdentityProperties properties = new IdentityProperties(URI.create("http://app.test"),
            Duration.ofHours(24), Duration.ofHours(1), Duration.ofSeconds(60));

    private final AccountMailer mailer = new AccountMailer(users, tokens, secureTokens,
            new IdentityEmails(properties), mail, new UuidV7Generator(clock), clock, properties);
    private final VerifyEmail verifyEmail =
            new VerifyEmail(tokens, users, secureTokens, clock, new RecordingAuditTrail());

    private User user;

    @BeforeEach
    void createUser() {
        user = User.restore(UUID.randomUUID(), EmailAddress.of("ann@example.com"), "Ann", "h", false, Instant.EPOCH);
        users.add(user);
    }

    @Test
    void linkInTheEmailVerifiesTheAccount() {
        mailer.sendVerification(user.id());

        assertThat(mail.sent).singleElement().satisfies(message -> {
            assertThat(message.to()).isEqualTo("ann@example.com");
            assertThat(message.textBody()).contains("http://app.test/verify-email?token=");
        });
        assertThat(tokens.byId.values()).singleElement()
                .satisfies(stored -> assertThat(mail.sent.getFirst().textBody()).doesNotContain(stored.tokenHash()));

        verifyEmail.handle(tokenFrom(0));

        assertThat(users.findById(user.id()).orElseThrow().isEmailVerified()).isTrue();
    }

    @Test
    void resendsAreThrottled() {
        mailer.sendVerification(user.id());
        mailer.sendVerification(user.id());
        assertThat(mail.sent).hasSize(1);

        clock.advance(Duration.ofSeconds(61));
        mailer.sendVerification(user.id());
        assertThat(mail.sent).hasSize(2);
    }

    @Test
    void verifyingRevokesOlderLinks() {
        mailer.sendVerification(user.id());
        clock.advance(Duration.ofMinutes(2));
        mailer.sendVerification(user.id());

        verifyEmail.handle(tokenFrom(1));

        assertThatThrownBy(() -> verifyEmail.handle(tokenFrom(0)))
                .isInstanceOf(InvalidVerificationTokenException.class);
    }

    @Test
    void verifiedUsersGetNoMoreVerificationEmails() {
        user.markEmailVerified();

        mailer.sendVerification(user.id());

        assertThat(mail.sent).isEmpty();
    }

    @Test
    void unknownTokenIsRejected() {
        assertThatThrownBy(() -> verifyEmail.handle("not-a-real-token"))
                .isInstanceOf(InvalidVerificationTokenException.class);
    }

    private String tokenFrom(int emailIndex) {
        var matcher = TOKEN.matcher(mail.sent.get(emailIndex).textBody());
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }

    private static final class MutableClock extends Clock {

        private Instant now;

        MutableClock(Instant start) {
            this.now = start;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }
    }
}
