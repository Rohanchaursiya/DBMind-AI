package ai.dbmind.api.identity.application;

import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Ends a session by revoking its refresh-token family. Idempotent and silent on unknown tokens. */
@Service
public class Logout {

    private final RefreshTokens refreshTokens;
    private final SecureTokens secureTokens;
    private final Clock clock;

    Logout(RefreshTokens refreshTokens, SecureTokens secureTokens, Clock clock) {
        this.refreshTokens = refreshTokens;
        this.secureTokens = secureTokens;
        this.clock = clock;
    }

    @Transactional
    public void handle(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        refreshTokens.findByHash(secureTokens.hash(rawRefreshToken))
                .ifPresent(token -> refreshTokens.revokeFamily(token.familyId(), clock.instant()));
    }
}
