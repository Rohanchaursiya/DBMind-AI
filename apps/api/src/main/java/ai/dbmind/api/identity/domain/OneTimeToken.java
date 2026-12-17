package ai.dbmind.api.identity.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * A single-use, expiring proof that the account owner received an email (verification or password
 * reset). Holds only the token's hash; the raw value exists only in the email.
 */
public final class OneTimeToken {

    private final UUID id;
    private final UUID userId;
    private final TokenPurpose purpose;
    private final String tokenHash;
    private final Instant createdAt;
    private final Instant expiresAt;
    private Instant usedAt;

    private OneTimeToken(UUID id, UUID userId, TokenPurpose purpose, String tokenHash, Instant createdAt,
            Instant expiresAt, Instant usedAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.userId = Objects.requireNonNull(userId, "userId");
        this.purpose = Objects.requireNonNull(purpose, "purpose");
        this.tokenHash = Objects.requireNonNull(tokenHash, "tokenHash");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
        this.usedAt = usedAt;
    }

    public static OneTimeToken issue(UUID id, UUID userId, TokenPurpose purpose, String tokenHash, Instant now,
            Duration ttl) {
        return new OneTimeToken(id, userId, purpose, tokenHash, now, now.plus(ttl), null);
    }

    public static OneTimeToken restore(UUID id, UUID userId, TokenPurpose purpose, String tokenHash,
            Instant createdAt, Instant expiresAt, Instant usedAt) {
        return new OneTimeToken(id, userId, purpose, tokenHash, createdAt, expiresAt, usedAt);
    }

    /** Unused, not expired, and issued for this purpose. */
    public boolean isUsableFor(TokenPurpose expected, Instant now) {
        return purpose == expected && usedAt == null && now.isBefore(expiresAt);
    }

    /** Marks the token used. Callers check {@link #isUsableFor} first and raise their own error. */
    public void markUsed(Instant now) {
        if (usedAt != null) {
            throw new IllegalStateException("Token already used: " + id);
        }
        usedAt = now;
    }

    public UUID id() {
        return id;
    }

    public UUID userId() {
        return userId;
    }

    public TokenPurpose purpose() {
        return purpose;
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
