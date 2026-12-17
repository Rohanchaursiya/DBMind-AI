package ai.dbmind.api.identity.infrastructure;

import ai.dbmind.api.identity.domain.OneTimeToken;
import ai.dbmind.api.identity.domain.TokenPurpose;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "one_time_tokens")
class OneTimeTokenEntity {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private TokenPurpose purpose;

    @Column(name = "token_hash", nullable = false, updatable = false)
    private String tokenHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false, updatable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    protected OneTimeTokenEntity() {}

    static OneTimeTokenEntity from(OneTimeToken token) {
        var entity = new OneTimeTokenEntity();
        entity.id = token.id();
        entity.userId = token.userId();
        entity.purpose = token.purpose();
        entity.tokenHash = token.tokenHash();
        entity.createdAt = token.createdAt();
        entity.expiresAt = token.expiresAt();
        entity.usedAt = token.usedAt();
        return entity;
    }

    void copyFrom(OneTimeToken token) {
        usedAt = token.usedAt();
    }

    OneTimeToken toDomain() {
        return OneTimeToken.restore(id, userId, purpose, tokenHash, createdAt, expiresAt, usedAt);
    }
}
