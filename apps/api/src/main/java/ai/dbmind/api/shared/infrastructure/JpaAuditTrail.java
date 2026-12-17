package ai.dbmind.api.shared.infrastructure;

import ai.dbmind.api.shared.audit.AuditEvent;
import ai.dbmind.api.shared.audit.AuditTrail;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Writes audit events to {@code audit_log} in the caller's transaction, so an action and its audit
 * entry commit or roll back together. Uses JPA like the modules do, so Hibernate orders the insert
 * after the rows it refers to (e.g. a user created in the same transaction).
 */
@Component
class JpaAuditTrail implements AuditTrail {

    private final EntityManager entityManager;
    private final JsonMapper json;

    JpaAuditTrail(EntityManager entityManager, JsonMapper json) {
        this.entityManager = entityManager;
        this.json = json;
    }

    @Override
    public void record(AuditEvent event) {
        entityManager.persist(new AuditLogEntity(event.workspaceId(), event.actorId(), event.action(),
                event.targetType(), event.targetId(), json.writeValueAsString(event.metadata())));
    }
}
