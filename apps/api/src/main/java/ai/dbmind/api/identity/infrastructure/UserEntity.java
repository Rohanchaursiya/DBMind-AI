package ai.dbmind.api.identity.infrastructure;

import ai.dbmind.api.identity.domain.EmailAddress;
import ai.dbmind.api.identity.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Persistence model for {@link User}. Kept separate so the domain has no JPA dependency. */
@Entity
@Table(name = "users")
class UserEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String email;

    @Column(name = "display_name")
    private String displayName;

    @Column(name = "password_hash")
    private String passwordHash;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected UserEntity() {}

    static UserEntity from(User user) {
        var entity = new UserEntity();
        entity.id = user.id();
        entity.copyFrom(user);
        entity.createdAt = user.createdAt();
        return entity;
    }

    void copyFrom(User user) {
        email = user.email().value();
        displayName = user.displayName();
        passwordHash = user.passwordHash();
        emailVerified = user.isEmailVerified();
    }

    User toDomain() {
        return User.restore(id, EmailAddress.of(email), displayName, passwordHash, emailVerified, createdAt);
    }
}
