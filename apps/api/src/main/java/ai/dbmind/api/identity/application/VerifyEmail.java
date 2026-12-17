package ai.dbmind.api.identity.application;

import ai.dbmind.api.identity.domain.EmailVerificationToken;
import ai.dbmind.api.identity.domain.InvalidVerificationTokenException;
import ai.dbmind.api.identity.domain.User;
import ai.dbmind.api.shared.audit.AuditEvent;
import ai.dbmind.api.shared.audit.AuditTrail;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Confirms an email address with the token from a verification email. */
@Service
public class VerifyEmail {

    private final VerificationTokens tokens;
    private final Users users;
    private final SecureTokens secureTokens;
    private final Clock clock;
    private final AuditTrail auditTrail;

    public VerifyEmail(VerificationTokens tokens, Users users, SecureTokens secureTokens, Clock clock,
            AuditTrail auditTrail) {
        this.tokens = tokens;
        this.users = users;
        this.secureTokens = secureTokens;
        this.clock = clock;
        this.auditTrail = auditTrail;
    }

    @Transactional
    public void handle(String rawToken) {
        Instant now = clock.instant();
        EmailVerificationToken token = tokens.findByHash(secureTokens.hash(rawToken))
                .orElseThrow(InvalidVerificationTokenException::new);
        token.consume(now);
        tokens.update(token);

        User user = users.findById(token.userId()).orElseThrow(InvalidVerificationTokenException::new);
        user.markEmailVerified();
        users.update(user);
        tokens.revokeOutstanding(user.id(), now);

        auditTrail.record(AuditEvent.action("user.email_verified").actor(user.id()).target("user", user.id()).build());
    }
}
