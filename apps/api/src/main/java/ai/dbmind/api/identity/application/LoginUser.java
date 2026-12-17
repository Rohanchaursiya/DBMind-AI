package ai.dbmind.api.identity.application;

import ai.dbmind.api.identity.domain.EmailAddress;
import ai.dbmind.api.identity.domain.EmailNotVerifiedException;
import ai.dbmind.api.identity.domain.InvalidCredentialsException;
import ai.dbmind.api.identity.domain.InvalidEmailException;
import ai.dbmind.api.identity.domain.User;
import ai.dbmind.api.shared.audit.AuditEvent;
import ai.dbmind.api.shared.audit.AuditTrail;
import java.time.Clock;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Signs a user in with email and password.
 *
 * <p>Unknown emails still pay for a password hash comparison, so response time does not reveal
 * whether an account exists. The "not verified" answer is only given after a correct password.
 */
@Service
public class LoginUser {

    private final Users users;
    private final PasswordHasher passwordHasher;
    private final LoginAttemptLimiter limiter;
    private final SessionIssuer sessions;
    private final Clock clock;
    private final AuditTrail auditTrail;
    private final String dummyHash;

    LoginUser(Users users, PasswordHasher passwordHasher, LoginAttemptLimiter limiter, SessionIssuer sessions,
            Clock clock, AuditTrail auditTrail) {
        this.users = users;
        this.passwordHasher = passwordHasher;
        this.limiter = limiter;
        this.sessions = sessions;
        this.clock = clock;
        this.auditTrail = auditTrail;
        this.dummyHash = passwordHasher.hash("timing-equalizer-not-a-real-password");
    }

    @Transactional
    public Result handle(Command command) {
        String accountKey = command.email() == null ? "" : command.email().trim().toLowerCase(Locale.ROOT);
        limiter.checkAllowed(accountKey, command.clientAddress());

        Optional<User> found = findUser(command.email());
        String hash = found.map(User::passwordHash).orElse(dummyHash);
        boolean passwordMatches = passwordHasher.matches(command.password(), hash);
        if (found.isEmpty() || !passwordMatches) {
            limiter.recordFailure(accountKey, command.clientAddress());
            throw new InvalidCredentialsException();
        }

        User user = found.get();
        if (!user.isEmailVerified()) {
            throw new EmailNotVerifiedException();
        }
        limiter.reset(accountKey);
        Session session = sessions.start(user.id(), clock.instant());
        auditTrail.record(AuditEvent.action("user.signed_in").actor(user.id()).target("user", user.id()).build());
        return new Result(user, session);
    }

    private Optional<User> findUser(String rawEmail) {
        try {
            return users.findByEmail(EmailAddress.of(rawEmail));
        } catch (InvalidEmailException e) {
            return Optional.empty();
        }
    }

    public record Command(String email, String password, String clientAddress) {

        @Override
        public String toString() {
            return "LoginUser.Command[email=%s, clientAddress=%s]".formatted(email, clientAddress);
        }
    }

    public record Result(User user, Session session) {}
}
