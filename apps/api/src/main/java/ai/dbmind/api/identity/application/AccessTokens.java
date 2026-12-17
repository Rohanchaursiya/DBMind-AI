package ai.dbmind.api.identity.application;

import java.time.Instant;
import java.util.UUID;

/** Port: short-lived, self-contained access tokens (signed JWTs in production). */
public interface AccessTokens {

    IssuedAccessToken issue(UUID userId, Instant now);

    record IssuedAccessToken(String value, Instant expiresAt) {

        @Override
        public String toString() {
            return "IssuedAccessToken[expiresAt=" + expiresAt + "]";
        }
    }
}
