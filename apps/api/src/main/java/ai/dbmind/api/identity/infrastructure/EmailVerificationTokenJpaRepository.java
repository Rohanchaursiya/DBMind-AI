package ai.dbmind.api.identity.infrastructure;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface EmailVerificationTokenJpaRepository extends JpaRepository<EmailVerificationTokenEntity, UUID> {

    Optional<EmailVerificationTokenEntity> findByTokenHash(String tokenHash);

    @Query("select max(t.createdAt) from EmailVerificationTokenEntity t where t.userId = :userId")
    Optional<Instant> findLatestCreatedAt(UUID userId);

    @Modifying
    @Query("update EmailVerificationTokenEntity t set t.usedAt = :now where t.userId = :userId and t.usedAt is null")
    void revokeOutstanding(UUID userId, Instant now);
}
