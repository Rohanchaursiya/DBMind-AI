package ai.dbmind.api.schema.application;

import ai.dbmind.api.schema.application.SchemaViews.EntityDetail;
import ai.dbmind.api.schema.application.SchemaViews.Graph;
import ai.dbmind.api.schema.application.SchemaViews.Snapshot;
import ai.dbmind.api.shared.pagination.CursorPage;
import ai.dbmind.api.shared.pagination.PageQuery;
import java.util.Optional;
import java.util.UUID;

/** Port: queries over stored snapshots. Every method is scoped to one connection. */
public interface SchemaSnapshots {

    Optional<Snapshot> latest(UUID connectionId);

    CursorPage<SchemaViews.Entity> entities(UUID snapshotId, EntityFilter filter, PageQuery page);

    Optional<EntityDetail> entity(UUID connectionId, UUID entityId);

    Graph graph(UUID snapshotId, int maxNodes);

    CursorPage<SchemaViews.Change> changes(UUID connectionId, ChangeFilter filter, PageQuery page);

    SchemaViews.ChangeCounts changeCounts(UUID connectionId, java.time.Instant since);

    /** @param kind null for every kind */
    record EntityFilter(String search, String kind) {}

    /** Detected at or after {@code from}, and before {@code to}; either may be null. */
    record ChangeFilter(java.time.Instant from, java.time.Instant to) {}
}
