package ai.dbmind.api.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.dbmind.api.identity.application.Fakes.InMemoryUsers;
import ai.dbmind.api.identity.application.Fakes.RecordingAuditTrail;
import ai.dbmind.api.identity.application.Fakes.RecordingEvents;
import ai.dbmind.api.identity.domain.EmailAddress;
import ai.dbmind.api.identity.domain.RegistrationAttemptedForExistingAccount;
import ai.dbmind.api.identity.domain.User;
import ai.dbmind.api.identity.domain.VerificationEmailRequested;
import ai.dbmind.api.identity.domain.WeakPasswordException;
import ai.dbmind.api.shared.id.UuidV7Generator;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RegisterUserTest {

    private final InMemoryUsers users = new InMemoryUsers();
    private final RecordingEvents events = new RecordingEvents();
    private final RecordingAuditTrail audit = new RecordingAuditTrail();
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-17T10:00:00Z"), ZoneOffset.UTC);
    private final RegisterUser registerUser =
            new RegisterUser(users, Fakes.PLAIN_HASHER, new UuidV7Generator(clock), clock, events, audit);

    @Test
    void createsAnUnverifiedAccountAndRequestsAVerificationEmail() {
        registerUser.handle(new RegisterUser.Command("Ann@Example.com", "Ann", "correct horse battery"));

        User user = users.findByEmail(EmailAddress.of("ann@example.com")).orElseThrow();
        assertThat(user.isEmailVerified()).isFalse();
        assertThat(user.passwordHash()).isEqualTo("{test}correct horse battery");
        assertThat(events.published).containsExactly(new VerificationEmailRequested(user.id()));
        assertThat(audit.recorded).extracting("action").containsExactly("user.registered");
    }

    @Test
    void verifiedEmailGetsANoticeInsteadOfASecondAccount() {
        User existing = existingUser(true);

        registerUser.handle(new RegisterUser.Command("ann@example.com", "Someone", "another long password"));

        assertThat(users.byId).hasSize(1);
        assertThat(events.published).containsExactly(new RegistrationAttemptedForExistingAccount(existing.id()));
    }

    @Test
    void unverifiedEmailGetsAFreshVerificationEmail() {
        User existing = existingUser(false);

        registerUser.handle(new RegisterUser.Command("ann@example.com", "Ann", "another long password"));

        assertThat(users.byId).hasSize(1);
        assertThat(events.published).containsExactly(new VerificationEmailRequested(existing.id()));
    }

    @Test
    void weakPasswordIsRejectedBeforeAnythingIsStored() {
        assertThatThrownBy(() -> registerUser.handle(new RegisterUser.Command("ann@example.com", "Ann", "short")))
                .isInstanceOf(WeakPasswordException.class);

        assertThat(users.byId).isEmpty();
        assertThat(events.published).isEmpty();
    }

    private User existingUser(boolean verified) {
        User user = User.restore(UUID.randomUUID(), EmailAddress.of("ann@example.com"), "Ann", "h", verified,
                Instant.EPOCH);
        users.add(user);
        return user;
    }
}
