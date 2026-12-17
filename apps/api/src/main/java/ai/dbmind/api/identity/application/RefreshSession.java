package ai.dbmind.api.identity.application;

import ai.dbmind.api.identity.domain.RefreshToken;
import ai.dbmind.api.identity.domain.SessionExpiredException;
import ai.dbmind.api.shared.audit.AuditEvent;
import ai.dbmind.api.shared.audit.AuditTrail;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Rotates a refresh token: the presented token is revoked and a new pair is issued in the same
 * family. Presenting a revoked token is treated as theft: the family is revoked and the session ends.
 */
@Service
public class RefreshSession {

    private final RefreshTokens refreshTokens;
    private final Users users;
    private final SecureTokens secureTokens;
    private final SessionIssuer sessions;
    private final Clock clock;
    private final AuditTrail auditTrail;

    RefreshSession(RefreshTokens refreshTokens, Users users, SecureTokens secureTokens, SessionIssuer sessions,
            Clock clock, AuditTrail auditTrail) {
        this.refreshTokens = refreshTokens;
        this.users = users;
        this.secureTokens = secureTokens;
        this.sessions = sessions;
        this.clock = clock;
        this.auditTrail = auditTrail;
    }

    // noRollbackFor: revoking the family on reuse must be committed even though we then fail.
    @Transactional(noRollbackFor = SessionExpiredException.class)
    public Session handle(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new SessionExpiredException();
        }
        Instant now = clock.instant();
        RefreshToken token = refreshTokens.findByHash(secureTokens.hash(rawRefreshToken))
                .orElseThrow(SessionExpiredException::new);

        if (token.isRevoked()) {
            refreshTokens.revokeFamily(token.familyId(), now);
            auditTrail.record(AuditEvent.action("session.refresh_token_reused")
                    .actor(token.userId())
                    .target("session", token.familyId())
                    .build());
            throw new SessionExpiredException();
        }
        if (token.isExpired(now) || users.findById(token.userId()).isEmpty()) {
            throw new SessionExpiredException();
        }

        token.revoke(now);
        refreshTokens.update(token);
        return sessions.continueFamily(token.userId(), token.familyId(), now);
    }
}
