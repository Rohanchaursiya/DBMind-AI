package ai.dbmind.api.schema.application;

import ai.dbmind.api.connection.api.ConnectionDirectory;
import ai.dbmind.api.schema.application.SchemaSnapshots.EntityFilter;
import ai.dbmind.api.schema.application.SchemaViews.EntityDetail;
import ai.dbmind.api.schema.application.SchemaViews.Graph;
import ai.dbmind.api.shared.error.NotFoundException;
import ai.dbmind.api.shared.pagination.CursorPage;
import ai.dbmind.api.shared.pagination.PageQuery;
import ai.dbmind.api.workspace.api.WorkspaceAccess;
import ai.dbmind.api.workspace.api.WorkspaceRole;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What the Schema Explorer reads. Any workspace member may explore. */
@Service
public class SchemaQueries {

    /** More than this many boxes is not a readable diagram; the list and search cover the rest. */
    public static final int MAX_GRAPH_NODES = 1_000;

    /** How far back the summary counts changes. */
    static final Duration RECENT_CHANGES = Duration.ofDays(7);

    private final SchemaSnapshots snapshots;
    private final ConnectionDirectory connections;
    private final WorkspaceAccess access;
    private final Clock clock;

    SchemaQueries(SchemaSnapshots snapshots, ConnectionDirectory connections, WorkspaceAccess access, Clock clock) {
        this.snapshots = snapshots;
        this.connections = connections;
        this.access = access;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public SchemaViews.Summary summary(UUID workspaceId, UUID connectionId) {
        requireConnection(workspaceId, connectionId);
        return new SchemaViews.Summary(snapshots.latest(connectionId),
                snapshots.changeCounts(connectionId, clock.instant().minus(RECENT_CHANGES)));
    }

    @Transactional(readOnly = true)
    public CursorPage<SchemaViews.Entity> entities(UUID workspaceId, UUID connectionId, EntityFilter filter,
            PageQuery page) {
        requireConnection(workspaceId, connectionId);
        return snapshots.latest(connectionId)
                .map(snapshot -> snapshots.entities(snapshot.id(), filter, page))
                .orElseGet(() -> new CursorPage<>(List.of(), null));
    }

    @Transactional(readOnly = true)
    public EntityDetail entity(UUID workspaceId, UUID connectionId, UUID entityId) {
        requireConnection(workspaceId, connectionId);
        return snapshots.entity(connectionId, entityId)
                .orElseThrow(() -> new NotFoundException("schema.entity_not_found", "This entity does not exist."));
    }

    @Transactional(readOnly = true)
    public Graph graph(UUID workspaceId, UUID connectionId) {
        requireConnection(workspaceId, connectionId);
        return snapshots.latest(connectionId)
                .map(snapshot -> snapshots.graph(snapshot.id(), MAX_GRAPH_NODES))
                .orElseGet(() -> new Graph(List.of(), List.of(), false));
    }

    @Transactional(readOnly = true)
    public CursorPage<SchemaViews.Change> changes(UUID workspaceId, UUID connectionId,
            SchemaSnapshots.ChangeFilter filter, PageQuery page) {
        requireConnection(workspaceId, connectionId);
        return snapshots.changes(connectionId, filter, page);
    }

    private void requireConnection(UUID workspaceId, UUID connectionId) {
        access.require(workspaceId, WorkspaceRole.VIEWER);
        if (!connections.exists(workspaceId, connectionId)) {
            throw new NotFoundException("connection.not_found", "This connection does not exist.");
        }
    }
}
