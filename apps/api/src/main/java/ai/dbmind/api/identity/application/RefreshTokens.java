package ai.dbmind.api.identity.application;

import ai.dbmind.api.identity.domain.RefreshToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Port: refresh token storage. */
public interface RefreshTokens {

    void add(RefreshToken token);

    void update(RefreshToken token);

    Optional<RefreshToken> findByHash(String tokenHash);

    void revokeFamily(UUID familyId, Instant now);

    /** Ends every session of the user, e.g. after a password change. */
    void revokeAllForUser(UUID userId, Instant now);
}
