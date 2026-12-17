package ai.dbmind.api.identity.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** A single-use, expiring proof that the account owner received an email. Holds only the token's hash. */
public final class EmailVerificationToken {

    private final UUID id;
    private final UUID userId;
    private final String tokenHash;
    private final Instant createdAt;
    private final Instant expiresAt;
    private Instant usedAt;

    private EmailVerificationToken(UUID id, UUID userId, String tokenHash, Instant createdAt, Instant expiresAt,
            Instant usedAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.userId = Objects.requireNonNull(userId, "userId");
        this.tokenHash = Objects.requireNonNull(tokenHash, "tokenHash");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
        this.usedAt = usedAt;
    }

    public static EmailVerificationToken issue(UUID id, UUID userId, String tokenHash, Instant now, Duration ttl) {
        return new EmailVerificationToken(id, userId, tokenHash, now, now.plus(ttl), null);
    }

    public static EmailVerificationToken restore(UUID id, UUID userId, String tokenHash, Instant createdAt,
            Instant expiresAt, Instant usedAt) {
        return new EmailVerificationToken(id, userId, tokenHash, createdAt, expiresAt, usedAt);
    }

    /** Marks the token used. Fails if it was already used or has expired. */
    public void consume(Instant now) {
        if (usedAt != null || !now.isBefore(expiresAt)) {
            throw new InvalidVerificationTokenException();
        }
        usedAt = now;
    }

    public UUID id() {
        return id;
    }

    public UUID userId() {
        return userId;
    }

    public String tokenHash() {
        return tokenHash;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant expiresAt() {
        return expiresAt;
    }

    public Instant usedAt() {
        return usedAt;
    }
}
