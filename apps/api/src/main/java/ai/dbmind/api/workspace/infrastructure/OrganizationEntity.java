package ai.dbmind.api.workspace.infrastructure;

import ai.dbmind.api.workspace.domain.Organization;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "organizations")
class OrganizationEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(name = "created_by", updatable = false)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected OrganizationEntity() {}

    static OrganizationEntity from(Organization organization) {
        var entity = new OrganizationEntity();
        entity.id = organization.id();
        entity.name = organization.name();
        entity.createdBy = organization.createdBy();
        entity.createdAt = organization.createdAt();
        return entity;
    }

    Organization toDomain() {
        return new Organization(id, name, createdBy, createdAt);
    }
}
