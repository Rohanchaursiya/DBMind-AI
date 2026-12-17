package ai.dbmind.api.workspace.infrastructure;

import ai.dbmind.api.workspace.application.Organizations;
import ai.dbmind.api.workspace.domain.Organization;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class JpaOrganizations implements Organizations {

    private final OrganizationJpaRepository repository;
    private final EntityManager entityManager;

    JpaOrganizations(OrganizationJpaRepository repository, EntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Override
    public void add(Organization organization) {
        entityManager.persist(OrganizationEntity.from(organization));
    }

    @Override
    public Optional<Organization> findCreatedBy(UUID userId) {
        return repository.findByCreatedBy(userId).map(OrganizationEntity::toDomain);
    }
}
