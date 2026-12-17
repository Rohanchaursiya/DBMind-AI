package ai.dbmind.api.identity.infrastructure;

import ai.dbmind.api.identity.domain.RefreshToken;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "refresh_tokens")
class RefreshTokenEntity {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "family_id", nullable = false, updatable = false)
    private UUID familyId;

    @Column(name = "token_hash", nullable = false, updatable = false)
    private String tokenHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false, updatable = false)
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    protected RefreshTokenEntity() {}

    static RefreshTokenEntity from(RefreshToken token) {
        var entity = new RefreshTokenEntity();
        entity.id = token.id();
        entity.userId = token.userId();
        entity.familyId = token.familyId();
        entity.tokenHash = token.tokenHash();
        entity.createdAt = token.createdAt();
        entity.expiresAt = token.expiresAt();
        entity.revokedAt = token.revokedAt();
        return entity;
    }

    void copyFrom(RefreshToken token) {
        revokedAt = token.revokedAt();
    }

    RefreshToken toDomain() {
        return RefreshToken.restore(id, userId, familyId, tokenHash, createdAt, expiresAt, revokedAt);
    }
}
