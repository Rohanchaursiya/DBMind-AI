package ai.dbmind.api.identity.infrastructure;

import ai.dbmind.api.identity.application.VerificationTokens;
import ai.dbmind.api.identity.domain.EmailVerificationToken;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class JpaVerificationTokens implements VerificationTokens {

    private final EmailVerificationTokenJpaRepository repository;
    private final EntityManager entityManager;

    JpaVerificationTokens(EmailVerificationTokenJpaRepository repository, EntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Override
    public void add(EmailVerificationToken token) {
        entityManager.persist(EmailVerificationTokenEntity.from(token));
    }

    @Override
    public void update(EmailVerificationToken token) {
        repository.findById(token.id())
                .orElseThrow(() -> new IllegalStateException("Token does not exist: " + token.id()))
                .copyFrom(token);
    }

    @Override
    public Optional<EmailVerificationToken> findByHash(String tokenHash) {
        return repository.findByTokenHash(tokenHash).map(EmailVerificationTokenEntity::toDomain);
    }

    @Override
    public Optional<Instant> latestIssuedAt(UUID userId) {
        return repository.findLatestCreatedAt(userId);
    }

    @Override
    public void revokeOutstanding(UUID userId, Instant now) {
        entityManager.flush(); // apply pending changes before the bulk update bypasses the persistence context
        repository.revokeOutstanding(userId, now);
    }
}
