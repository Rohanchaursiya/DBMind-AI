package ai.dbmind.api.discovery.infrastructure;

import ai.dbmind.api.discovery.application.DiscoveryRuns;
import ai.dbmind.api.discovery.domain.DiscoveryRun;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Plain JDBC: the table is shared with the collector, which updates runs without JPA, so the API
 * must not cache their state.
 */
@Repository
class JdbcDiscoveryRuns implements DiscoveryRuns {

    private static final String COLUMNS = """
            id, workspace_id, connection_id, status, trigger, requested_by, queued_at, started_at, finished_at,
            entity_count, changed, error""";

    private final JdbcClient jdbc;

    JdbcDiscoveryRuns(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public DiscoveryRun enqueue(DiscoveryRun run) {
        // The partial unique index makes this a no-op while the connection has an active run.
        Optional<DiscoveryRun> inserted = jdbc.sql("""
                INSERT INTO discovery_runs (id, workspace_id, connection_id, status, trigger, requested_by, queued_at)
                VALUES (:id, :workspaceId, :connectionId, 'QUEUED', :trigger, :requestedBy, :queuedAt)
                ON CONFLICT (connection_id) WHERE status IN ('QUEUED', 'RUNNING') DO NOTHING
                RETURNING %s""".formatted(COLUMNS))
                .param("id", run.id())
                .param("workspaceId", run.workspaceId())
                .param("connectionId", run.connectionId())
                .param("trigger", run.trigger().name())
                .param("requestedBy", run.requestedBy())
                .param("queuedAt", Timestamp.from(run.queuedAt()))
                .query(JdbcDiscoveryRuns::map)
                .optional();
        return inserted.orElseGet(() -> jdbc.sql("""
                SELECT %s FROM discovery_runs WHERE connection_id = :connectionId AND status IN ('QUEUED', 'RUNNING')"""
                .formatted(COLUMNS))
                .param("connectionId", run.connectionId())
                .query(JdbcDiscoveryRuns::map)
                .single());
    }

    @Override
    public List<DiscoveryRun> recent(UUID workspaceId, UUID connectionId, int limit) {
        return jdbc.sql("""
                SELECT %s FROM discovery_runs
                WHERE workspace_id = :workspaceId AND connection_id = :connectionId
                ORDER BY queued_at DESC, id DESC LIMIT :limit""".formatted(COLUMNS))
                .param("workspaceId", workspaceId)
                .param("connectionId", connectionId)
                .param("limit", limit)
                .query(JdbcDiscoveryRuns::map)
                .list();
    }

    @Override
    public Optional<DiscoveryRun> find(UUID workspaceId, UUID connectionId, UUID runId) {
        return jdbc.sql("""
                SELECT %s FROM discovery_runs
                WHERE workspace_id = :workspaceId AND connection_id = :connectionId AND id = :id""".formatted(COLUMNS))
                .param("workspaceId", workspaceId)
                .param("connectionId", connectionId)
                .param("id", runId)
                .query(JdbcDiscoveryRuns::map)
                .optional();
    }

    private static DiscoveryRun map(ResultSet rs, int row) throws SQLException {
        return new DiscoveryRun(
                rs.getObject("id", UUID.class),
                rs.getObject("workspace_id", UUID.class),
                rs.getObject("connection_id", UUID.class),
                DiscoveryRun.Status.valueOf(rs.getString("status")),
                DiscoveryRun.Trigger.valueOf(rs.getString("trigger")),
                rs.getObject("requested_by", UUID.class),
                instant(rs, "queued_at"),
                instant(rs, "started_at"),
                instant(rs, "finished_at"),
                (Integer) rs.getObject("entity_count"),
                (Boolean) rs.getObject("changed"),
                rs.getString("error"));
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp timestamp = rs.getTimestamp(column);
        return timestamp == null ? null : timestamp.toInstant();
    }
}
