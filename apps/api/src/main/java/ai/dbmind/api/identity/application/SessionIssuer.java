package ai.dbmind.api.identity.application;

import ai.dbmind.api.identity.domain.RefreshToken;
import ai.dbmind.api.shared.id.IdGenerator;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Creates the access + refresh token pair for a session. */
@Component
class SessionIssuer {

    private final AccessTokens accessTokens;
    private final RefreshTokens refreshTokens;
    private final SecureTokens secureTokens;
    private final IdGenerator ids;
    private final SessionProperties properties;

    SessionIssuer(AccessTokens accessTokens, RefreshTokens refreshTokens, SecureTokens secureTokens, IdGenerator ids,
            SessionProperties properties) {
        this.accessTokens = accessTokens;
        this.refreshTokens = refreshTokens;
        this.secureTokens = secureTokens;
        this.ids = ids;
        this.properties = properties;
    }

    /** First tokens of a new sign-in. */
    Session start(UUID userId, Instant now) {
        return issue(userId, ids.newId(), now);
    }

    /** Next tokens in an existing sign-in. */
    Session continueFamily(UUID userId, UUID familyId, Instant now) {
        return issue(userId, familyId, now);
    }

    private Session issue(UUID userId, UUID familyId, Instant now) {
        var refresh = secureTokens.issue();
        var token = RefreshToken.issue(ids.newId(), userId, familyId, refresh.hash(), now, properties.refreshTokenTtl());
        refreshTokens.add(token);
        var access = accessTokens.issue(userId, now);
        return new Session(access.value(), access.expiresAt(), refresh.raw(), token.expiresAt());
    }
}
