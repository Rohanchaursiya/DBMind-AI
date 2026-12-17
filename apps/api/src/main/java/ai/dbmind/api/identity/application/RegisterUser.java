package ai.dbmind.api.identity.application;

import ai.dbmind.api.identity.domain.EmailAddress;
import ai.dbmind.api.identity.domain.PasswordPolicy;
import ai.dbmind.api.identity.domain.RegistrationAttemptedForExistingAccount;
import ai.dbmind.api.identity.domain.User;
import ai.dbmind.api.identity.domain.VerificationEmailRequested;
import ai.dbmind.api.shared.audit.AuditEvent;
import ai.dbmind.api.shared.audit.AuditTrail;
import ai.dbmind.api.shared.id.IdGenerator;
import java.time.Clock;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates an account and asks for a verification email.
 *
 * <p>The caller cannot tell whether the email was already registered: the outcome and the work
 * done (including the expensive password hash) are the same either way. The account owner is
 * told by email instead.
 */
@Service
public class RegisterUser {

    private final Users users;
    private final PasswordHasher passwordHasher;
    private final IdGenerator ids;
    private final Clock clock;
    private final ApplicationEventPublisher events;
    private final AuditTrail auditTrail;

    public RegisterUser(Users users, PasswordHasher passwordHasher, IdGenerator ids, Clock clock,
            ApplicationEventPublisher events, AuditTrail auditTrail) {
        this.users = users;
        this.passwordHasher = passwordHasher;
        this.ids = ids;
        this.clock = clock;
        this.events = events;
        this.auditTrail = auditTrail;
    }

    @Transactional
    public void handle(Command command) {
        EmailAddress email = EmailAddress.of(command.email());
        PasswordPolicy.check(command.password(), email);
        String passwordHash = passwordHasher.hash(command.password()); // always, to keep timing uniform

        users.findByEmail(email).ifPresentOrElse(
                existing -> events.publishEvent(existing.isEmailVerified()
                        ? new RegistrationAttemptedForExistingAccount(existing.id())
                        : new VerificationEmailRequested(existing.id())),
                () -> createAccount(email, command.displayName(), passwordHash));
    }

    private void createAccount(EmailAddress email, String displayName, String passwordHash) {
        User user = User.register(ids.newId(), email, displayName, passwordHash, clock.instant());
        users.add(user);
        auditTrail.record(AuditEvent.action("user.registered").actor(user.id()).target("user", user.id()).build());
        events.publishEvent(new VerificationEmailRequested(user.id()));
    }

    public record Command(String email, String displayName, String password) {

        @Override
        public String toString() {
            return "RegisterUser.Command[email=%s, displayName=%s]".formatted(email, displayName);
        }
    }
}
