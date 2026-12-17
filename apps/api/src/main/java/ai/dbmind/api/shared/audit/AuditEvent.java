package ai.dbmind.api.shared.audit;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * One audited action. {@code metadata} describes what changed and must never contain secrets
 * (passwords, connection strings, tokens).
 *
 * @param workspaceId the tenant the action belongs to; null for account-level actions
 * @param actorId     the user who acted; null for system actions
 * @param action      dot-separated verb, e.g. {@code connection.created}
 */
public record AuditEvent(
        UUID workspaceId,
        UUID actorId,
        String action,
        String targetType,
        String targetId,
        Map<String, Object> metadata) {

    public AuditEvent {
        Objects.requireNonNull(action, "action");
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }

    public static Builder action(String action) {
        return new Builder(action);
    }

    public static final class Builder {

        private final String action;
        private UUID workspaceId;
        private UUID actorId;
        private String targetType;
        private String targetId;
        private Map<String, Object> metadata = Map.of();

        private Builder(String action) {
            this.action = action;
        }

        public Builder workspace(UUID workspaceId) {
            this.workspaceId = workspaceId;
            return this;
        }

        public Builder actor(UUID actorId) {
            this.actorId = actorId;
            return this;
        }

        public Builder target(String type, Object id) {
            this.targetType = type;
            this.targetId = id == null ? null : id.toString();
            return this;
        }

        public Builder metadata(Map<String, Object> metadata) {
            this.metadata = metadata;
            return this;
        }

        public AuditEvent build() {
            return new AuditEvent(workspaceId, actorId, action, targetType, targetId, metadata);
        }
    }
}
