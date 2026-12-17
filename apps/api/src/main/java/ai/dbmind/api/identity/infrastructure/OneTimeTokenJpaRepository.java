package ai.dbmind.api.identity.infrastructure;

import ai.dbmind.api.identity.domain.TokenPurpose;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface OneTimeTokenJpaRepository extends JpaRepository<OneTimeTokenEntity, UUID> {

    Optional<OneTimeTokenEntity> findByTokenHash(String tokenHash);

    @Query("select max(t.createdAt) from OneTimeTokenEntity t where t.userId = :userId and t.purpose = :purpose")
    Optional<Instant> findLatestCreatedAt(UUID userId, TokenPurpose purpose);

    @Modifying
    @Query("""
            update OneTimeTokenEntity t set t.usedAt = :now
            where t.userId = :userId and t.purpose = :purpose and t.usedAt is null""")
    void revokeOutstanding(UUID userId, TokenPurpose purpose, Instant now);
}
