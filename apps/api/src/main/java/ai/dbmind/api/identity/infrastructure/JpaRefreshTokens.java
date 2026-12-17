package ai.dbmind.api.identity.infrastructure;

import ai.dbmind.api.identity.application.RefreshTokens;
import ai.dbmind.api.identity.domain.RefreshToken;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class JpaRefreshTokens implements RefreshTokens {

    private final RefreshTokenJpaRepository repository;
    private final EntityManager entityManager;

    JpaRefreshTokens(RefreshTokenJpaRepository repository, EntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Override
    public void add(RefreshToken token) {
        entityManager.persist(RefreshTokenEntity.from(token));
    }

    @Override
    public void update(RefreshToken token) {
        repository.findById(token.id())
                .orElseThrow(() -> new IllegalStateException("Refresh token does not exist: " + token.id()))
                .copyFrom(token);
    }

    @Override
    public Optional<RefreshToken> findByHash(String tokenHash) {
        return repository.findByTokenHash(tokenHash).map(RefreshTokenEntity::toDomain);
    }

    @Override
    public void revokeFamily(UUID familyId, Instant now) {
        entityManager.flush(); // the bulk update bypasses the persistence context
        repository.revokeFamily(familyId, now);
        entityManager.clear();
    }

    @Override
    public void revokeAllForUser(UUID userId, Instant now) {
        entityManager.flush();
        repository.revokeAllForUser(userId, now);
    }
}
