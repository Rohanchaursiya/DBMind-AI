package ai.dbmind.api.identity.application;

import ai.dbmind.api.identity.domain.EmailVerificationToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Port: verification token storage. */
public interface VerificationTokens {

    void add(EmailVerificationToken token);

    void update(EmailVerificationToken token);

    Optional<EmailVerificationToken> findByHash(String tokenHash);

    /** When the user's most recent token was issued, if any. Used to throttle resends. */
    Optional<Instant> latestIssuedAt(UUID userId);

    /** Marks every unused token of the user as used, so older links stop working. */
    void revokeOutstanding(UUID userId, Instant now);
}
