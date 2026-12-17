package ai.dbmind.api.identity.application;

import ai.dbmind.api.identity.domain.OneTimeToken;
import ai.dbmind.api.identity.domain.TokenPurpose;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Port: storage of verification and password reset tokens. */
public interface OneTimeTokens {

    void add(OneTimeToken token);

    void update(OneTimeToken token);

    Optional<OneTimeToken> findByHash(String tokenHash);

    /** When the user's latest token for this purpose was issued, if any. Used to throttle emails. */
    Optional<Instant> latestIssuedAt(UUID userId, TokenPurpose purpose);

    /** Marks every unused token of the user for this purpose as used, so older links stop working. */
    void revokeOutstanding(UUID userId, TokenPurpose purpose, Instant now);
}
