package ai.dbmind.api.shared.infrastructure;

import ai.dbmind.api.shared.audit.AuditEvent;
import ai.dbmind.api.shared.audit.AuditTrail;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Writes audit events to {@code audit_log}. Uses the caller's transaction, so an action and its
 * audit entry are committed (or rolled back) together.
 */
@Component
class JdbcAuditTrail implements AuditTrail {

    private final JdbcClient jdbc;
    private final JsonMapper json;

    JdbcAuditTrail(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Override
    public void record(AuditEvent event) {
        jdbc.sql("""
                INSERT INTO audit_log (workspace_id, actor_id, action, target_type, target_id, metadata)
                VALUES (:workspaceId, :actorId, :action, :targetType, :targetId, CAST(:metadata AS jsonb))
                """)
                .param("workspaceId", event.workspaceId())
                .param("actorId", event.actorId())
                .param("action", event.action())
                .param("targetType", event.targetType())
                .param("targetId", event.targetId())
                .param("metadata", json.writeValueAsString(event.metadata()))
                .update();
    }
}
