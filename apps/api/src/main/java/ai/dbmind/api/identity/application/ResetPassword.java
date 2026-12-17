package ai.dbmind.api.identity.application;

import ai.dbmind.api.identity.domain.InvalidPasswordResetTokenException;
import ai.dbmind.api.identity.domain.OneTimeToken;
import ai.dbmind.api.identity.domain.PasswordPolicy;
import ai.dbmind.api.identity.domain.TokenPurpose;
import ai.dbmind.api.identity.domain.User;
import ai.dbmind.api.shared.audit.AuditEvent;
import ai.dbmind.api.shared.audit.AuditTrail;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sets a new password with a token from a reset email, then signs the account out everywhere: if
 * the reset was needed because someone else got in, their sessions must end too. The link also
 * proves control of the inbox, so the email counts as verified.
 */
@Service
public class ResetPassword {

    private final OneTimeTokens tokens;
    private final Users users;
    private final RefreshTokens refreshTokens;
    private final PasswordHasher passwordHasher;
    private final LoginAttemptLimiter limiter;
    private final SecureTokens secureTokens;
    private final Clock clock;
    private final AuditTrail auditTrail;

    ResetPassword(OneTimeTokens tokens, Users users, RefreshTokens refreshTokens, PasswordHasher passwordHasher,
            LoginAttemptLimiter limiter, SecureTokens secureTokens, Clock clock, AuditTrail auditTrail) {
        this.tokens = tokens;
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwordHasher = passwordHasher;
        this.limiter = limiter;
        this.secureTokens = secureTokens;
        this.clock = clock;
        this.auditTrail = auditTrail;
    }

    @Transactional
    public void handle(String rawToken, String newPassword) {
        Instant now = clock.instant();
        OneTimeToken token = tokens.findByHash(secureTokens.hash(rawToken))
                .filter(found -> found.isUsableFor(TokenPurpose.PASSWORD_RESET, now))
                .orElseThrow(InvalidPasswordResetTokenException::new);
        User user = users.findById(token.userId()).orElseThrow(InvalidPasswordResetTokenException::new);
        PasswordPolicy.check(newPassword, user.email()); // before using up the token, so the user can retry

        token.markUsed(now);
        tokens.update(token);
        tokens.revokeOutstanding(user.id(), TokenPurpose.PASSWORD_RESET, now);

        user.changePassword(passwordHasher.hash(newPassword));
        user.markEmailVerified();
        users.update(user);

        refreshTokens.revokeAllForUser(user.id(), now);
        limiter.reset(user.email().value());
        auditTrail.record(AuditEvent.action("user.password_reset").actor(user.id()).target("user", user.id()).build());
    }
}
