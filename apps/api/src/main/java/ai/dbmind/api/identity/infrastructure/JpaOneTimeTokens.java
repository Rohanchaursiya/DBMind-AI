package ai.dbmind.api.identity.infrastructure;

import ai.dbmind.api.identity.application.OneTimeTokens;
import ai.dbmind.api.identity.domain.OneTimeToken;
import ai.dbmind.api.identity.domain.TokenPurpose;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class JpaOneTimeTokens implements OneTimeTokens {

    private final OneTimeTokenJpaRepository repository;
    private final EntityManager entityManager;

    JpaOneTimeTokens(OneTimeTokenJpaRepository repository, EntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Override
    public void add(OneTimeToken token) {
        entityManager.persist(OneTimeTokenEntity.from(token));
    }

    @Override
    public void update(OneTimeToken token) {
        repository.findById(token.id())
                .orElseThrow(() -> new IllegalStateException("Token does not exist: " + token.id()))
                .copyFrom(token);
    }

    @Override
    public Optional<OneTimeToken> findByHash(String tokenHash) {
        return repository.findByTokenHash(tokenHash).map(OneTimeTokenEntity::toDomain);
    }

    @Override
    public Optional<Instant> latestIssuedAt(UUID userId, TokenPurpose purpose) {
        return repository.findLatestCreatedAt(userId, purpose);
    }

    @Override
    public void revokeOutstanding(UUID userId, TokenPurpose purpose, Instant now) {
        entityManager.flush(); // apply pending changes before the bulk update bypasses the persistence context
        repository.revokeOutstanding(userId, purpose, now);
    }
}
