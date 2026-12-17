package ai.dbmind.api.identity.infrastructure;

import ai.dbmind.api.identity.domain.EmailVerificationToken;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "email_verification_tokens")
class EmailVerificationTokenEntity {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "token_hash", nullable = false, updatable = false)
    private String tokenHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false, updatable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    protected EmailVerificationTokenEntity() {}

    static EmailVerificationTokenEntity from(EmailVerificationToken token) {
        var entity = new EmailVerificationTokenEntity();
        entity.id = token.id();
        entity.userId = token.userId();
        entity.tokenHash = token.tokenHash();
        entity.createdAt = token.createdAt();
        entity.expiresAt = token.expiresAt();
        entity.usedAt = token.usedAt();
        return entity;
    }

    void copyFrom(EmailVerificationToken token) {
        usedAt = token.usedAt();
    }

    EmailVerificationToken toDomain() {
        return EmailVerificationToken.restore(id, userId, tokenHash, createdAt, expiresAt, usedAt);
    }
}
