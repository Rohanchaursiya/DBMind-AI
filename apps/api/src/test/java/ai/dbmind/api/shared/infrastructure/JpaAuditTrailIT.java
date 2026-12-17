package ai.dbmind.api.shared.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import ai.dbmind.api.TestcontainersConfiguration;
import ai.dbmind.api.shared.audit.AuditEvent;
import ai.dbmind.api.shared.audit.AuditTrail;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JpaAuditTrailIT {

    @Autowired
    AuditTrail auditTrail;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TransactionTemplate transaction;

    @Test
    void recordsEventWithJsonMetadata() {
        String targetId = UUID.randomUUID().toString();

        transaction.executeWithoutResult(status -> auditTrail.record(AuditEvent.action("connection.created")
                .target("connection", targetId)
                .metadata(Map.of("type", "POSTGRESQL"))
                .build()));

        var row = jdbc.sql("SELECT action, metadata->>'type' AS type FROM audit_log WHERE target_id = ?")
                .param(targetId)
                .query((rs, n) -> Map.of("action", rs.getString("action"), "type", rs.getString("type")))
                .single();
        assertThat(row).containsEntry("action", "connection.created").containsEntry("type", "POSTGRESQL");
    }
}
