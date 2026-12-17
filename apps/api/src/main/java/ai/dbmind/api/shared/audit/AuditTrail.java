package ai.dbmind.api.shared.audit;

/** Append-only record of sensitive actions. Implementations must not throw for valid events. */
public interface AuditTrail {

    void record(AuditEvent event);
}
