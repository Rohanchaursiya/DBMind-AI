package ai.dbmind.api.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.dbmind.api.identity.application.Fakes.CountingLimiter;
import ai.dbmind.api.identity.application.Fakes.InMemoryRefreshTokens;
import ai.dbmind.api.identity.application.Fakes.InMemoryTokens;
import ai.dbmind.api.identity.application.Fakes.InMemoryUsers;
import ai.dbmind.api.identity.application.Fakes.RecordingAuditTrail;
import ai.dbmind.api.identity.application.Fakes.RecordingEmailSender;
import ai.dbmind.api.identity.application.Fakes.RecordingEvents;
import ai.dbmind.api.identity.domain.EmailAddress;
import ai.dbmind.api.identity.domain.InvalidPasswordResetTokenException;
import ai.dbmind.api.identity.domain.PasswordResetRequested;
import ai.dbmind.api.identity.domain.User;
import ai.dbmind.api.identity.domain.WeakPasswordException;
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

class PasswordResetTest {

    private static final Pattern TOKEN = Pattern.compile("token=([A-Za-z0-9_-]+)");
    private static final String NEW_PASSWORD = "a brand new passphrase";

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-17T10:00:00Z"), ZoneOffset.UTC);
    private final InMemoryUsers users = new InMemoryUsers();
    private final InMemoryTokens tokens = new InMemoryTokens();
    private final InMemoryRefreshTokens refreshTokens = new InMemoryRefreshTokens();
    private final CountingLimiter limiter = new CountingLimiter();
    private final RecordingEvents events = new RecordingEvents();
    private final RecordingEmailSender mail = new RecordingEmailSender();
    private final SecureTokens secureTokens = new SecureTokens();
    private final IdentityProperties properties = new IdentityProperties(URI.create("http://app.test"),
            Duration.ofHours(24), Duration.ofHours(1), Duration.ofSeconds(60));
    private final UuidV7Generator ids = new UuidV7Generator(clock);

    private final RequestPasswordReset request = new RequestPasswordReset(users, events);
    private final AccountMailer mailer = new AccountMailer(users, tokens, secureTokens,
            new IdentityEmails(properties), mail, ids, clock, properties);
    private final ResetPassword reset = new ResetPassword(tokens, users, refreshTokens, Fakes.PLAIN_HASHER, limiter,
            secureTokens, clock, new RecordingAuditTrail());

    private User ann;

    @BeforeEach
    void createUser() {
        ann = User.restore(UUID.randomUUID(), EmailAddress.of("ann@example.com"), "Ann",
                Fakes.PLAIN_HASHER.hash("the old passphrase"), false, Instant.EPOCH);
        users.add(ann);
    }

    @Test
    void requestsAreSilentForUnknownOrMalformedEmails() {
        request.handle("nobody@example.com");
        request.handle("not an email");

        assertThat(events.published).isEmpty();
    }

    @Test
    void resetChangesThePasswordVerifiesTheEmailAndEndsSessions() {
        var session = ai.dbmind.api.identity.domain.RefreshToken.issue(UUID.randomUUID(), ann.id(), UUID.randomUUID(),
                "h", clock.instant(), Duration.ofDays(14));
        refreshTokens.add(session);
        limiter.failures.put("ann@example.com", 5);

        request.handle("Ann@Example.com");
        assertThat(events.published).containsExactly(new PasswordResetRequested(ann.id()));
        mailer.sendPasswordReset(ann.id());

        reset.handle(tokenFromEmail(), NEW_PASSWORD);

        User updated = users.findById(ann.id()).orElseThrow();
        assertThat(Fakes.PLAIN_HASHER.matches(NEW_PASSWORD, updated.passwordHash())).isTrue();
        assertThat(updated.isEmailVerified()).isTrue();
        assertThat(session.isRevoked()).isTrue();
        assertThat(limiter.failures).doesNotContainKey("ann@example.com");
    }

    @Test
    void linkWorksOnce() {
        mailer.sendPasswordReset(ann.id());
        String token = tokenFromEmail();
        reset.handle(token, NEW_PASSWORD);

        assertThatThrownBy(() -> reset.handle(token, "yet another passphrase"))
                .isInstanceOf(InvalidPasswordResetTokenException.class);
    }

    @Test
    void weakPasswordKeepsTheLinkUsable() {
        mailer.sendPasswordReset(ann.id());
        String token = tokenFromEmail();

        assertThatThrownBy(() -> reset.handle(token, "short")).isInstanceOf(WeakPasswordException.class);

        reset.handle(token, NEW_PASSWORD);
    }

    @Test
    void verificationTokensCannotResetPasswords() {
        mailer.sendVerification(ann.id());

        assertThatThrownBy(() -> reset.handle(tokenFromEmail(), NEW_PASSWORD))
                .isInstanceOf(InvalidPasswordResetTokenException.class);
    }

    private String tokenFromEmail() {
        var matcher = TOKEN.matcher(mail.sent.getLast().textBody());
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }
}
