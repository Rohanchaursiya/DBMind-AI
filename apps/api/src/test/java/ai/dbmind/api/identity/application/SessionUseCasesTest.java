package ai.dbmind.api.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.dbmind.api.identity.application.Fakes.CountingLimiter;
import ai.dbmind.api.identity.application.Fakes.InMemoryRefreshTokens;
import ai.dbmind.api.identity.application.Fakes.InMemoryUsers;
import ai.dbmind.api.identity.application.Fakes.RecordingAuditTrail;
import ai.dbmind.api.identity.domain.EmailAddress;
import ai.dbmind.api.identity.domain.EmailNotVerifiedException;
import ai.dbmind.api.identity.domain.InvalidCredentialsException;
import ai.dbmind.api.identity.domain.SessionExpiredException;
import ai.dbmind.api.identity.domain.TooManyLoginAttemptsException;
import ai.dbmind.api.identity.domain.User;
import ai.dbmind.api.shared.id.UuidV7Generator;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Login, refresh and logout working together on in-memory ports. */
class SessionUseCasesTest {

    private static final String PASSWORD = "correct horse battery";

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-17T10:00:00Z"), ZoneOffset.UTC);
    private final InMemoryUsers users = new InMemoryUsers();
    private final InMemoryRefreshTokens refreshTokens = new InMemoryRefreshTokens();
    private final CountingLimiter limiter = new CountingLimiter();
    private final RecordingAuditTrail audit = new RecordingAuditTrail();
    private final SecureTokens secureTokens = new SecureTokens();
    private final SessionProperties properties = new SessionProperties("x".repeat(32), Duration.ofMinutes(15),
            Duration.ofDays(14), true, 10, 50, Duration.ofMinutes(15));
    private final SessionIssuer issuer = new SessionIssuer(Fakes.FAKE_ACCESS_TOKENS, refreshTokens, secureTokens,
            new UuidV7Generator(clock), properties);

    private final LoginUser login = new LoginUser(users, Fakes.PLAIN_HASHER, limiter, issuer, clock, audit);
    private final RefreshSession refresh = new RefreshSession(refreshTokens, users, secureTokens, issuer, clock, audit);
    private final Logout logout = new Logout(refreshTokens, secureTokens, clock);

    private User ann;

    @BeforeEach
    void createVerifiedUser() {
        ann = User.restore(UUID.randomUUID(), EmailAddress.of("ann@example.com"), "Ann",
                Fakes.PLAIN_HASHER.hash(PASSWORD), true, Instant.EPOCH);
        users.add(ann);
    }

    @Test
    void correctPasswordStartsASession() {
        var result = login.handle(new LoginUser.Command("ANN@example.com ", PASSWORD, "10.0.0.1"));

        assertThat(result.user().id()).isEqualTo(ann.id());
        assertThat(result.session().accessToken()).isEqualTo("access-for-" + ann.id());
        assertThat(result.session().refreshToken()).isNotBlank();
        assertThat(refreshTokens.byId.values()).singleElement()
                .satisfies(stored -> assertThat(stored.tokenHash()).isNotEqualTo(result.session().refreshToken()));
        assertThat(audit.recorded).extracting("action").containsExactly("user.signed_in");
    }

    @Test
    void wrongPasswordAndUnknownEmailFailTheSameWay() {
        assertThatThrownBy(() -> login.handle(new LoginUser.Command("ann@example.com", "wrong password!", "ip")))
                .isInstanceOf(InvalidCredentialsException.class);
        assertThatThrownBy(() -> login.handle(new LoginUser.Command("nobody@example.com", PASSWORD, "ip")))
                .isInstanceOf(InvalidCredentialsException.class);
        assertThatThrownBy(() -> login.handle(new LoginUser.Command("not an email", PASSWORD, "ip")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void unverifiedAccountsAreToldOnlyAfterACorrectPassword() {
        User bob = User.restore(UUID.randomUUID(), EmailAddress.of("bob@example.com"), "Bob",
                Fakes.PLAIN_HASHER.hash(PASSWORD), false, Instant.EPOCH);
        users.add(bob);

        assertThatThrownBy(() -> login.handle(new LoginUser.Command("bob@example.com", "wrong password!", "ip")))
                .isInstanceOf(InvalidCredentialsException.class);
        assertThatThrownBy(() -> login.handle(new LoginUser.Command("bob@example.com", PASSWORD, "ip")))
                .isInstanceOf(EmailNotVerifiedException.class);
    }

    @Test
    void failuresAreCountedAndASuccessResetsThem() {
        limiter.limit = 3;
        for (int i = 0; i < 3; i++) {
            assertThatThrownBy(() -> login.handle(new LoginUser.Command("ann@example.com", "nope nope nope", "ip")))
                    .isInstanceOf(InvalidCredentialsException.class);
        }
        assertThatThrownBy(() -> login.handle(new LoginUser.Command("ann@example.com", PASSWORD, "ip")))
                .isInstanceOf(TooManyLoginAttemptsException.class);

        limiter.failures.clear();
        login.handle(new LoginUser.Command("ann@example.com", PASSWORD, "ip"));
        assertThat(limiter.failures).isEmpty();
    }

    @Test
    void refreshRotatesTheToken() {
        Session first = login.handle(new LoginUser.Command("ann@example.com", PASSWORD, "ip")).session();

        Session second = refresh.handle(first.refreshToken());

        assertThat(second.refreshToken()).isNotEqualTo(first.refreshToken());
        UUID family = refreshTokens.byId.values().iterator().next().familyId();
        assertThat(refreshTokens.activeInFamily(family)).isEqualTo(1);
    }

    @Test
    void reusingARotatedTokenEndsTheWholeSession() {
        Session first = login.handle(new LoginUser.Command("ann@example.com", PASSWORD, "ip")).session();
        Session second = refresh.handle(first.refreshToken());

        assertThatThrownBy(() -> refresh.handle(first.refreshToken())).isInstanceOf(SessionExpiredException.class);

        assertThatThrownBy(() -> refresh.handle(second.refreshToken())).isInstanceOf(SessionExpiredException.class);
        assertThat(audit.recorded).extracting("action").contains("session.refresh_token_reused");
    }

    @Test
    void logoutRevokesTheSession() {
        Session session = login.handle(new LoginUser.Command("ann@example.com", PASSWORD, "ip")).session();

        logout.handle(session.refreshToken());

        assertThatThrownBy(() -> refresh.handle(session.refreshToken())).isInstanceOf(SessionExpiredException.class);
    }

    @Test
    void missingOrUnknownRefreshTokensAreRejected() {
        assertThatThrownBy(() -> refresh.handle(null)).isInstanceOf(SessionExpiredException.class);
        assertThatThrownBy(() -> refresh.handle("made-up")).isInstanceOf(SessionExpiredException.class);
    }
}
