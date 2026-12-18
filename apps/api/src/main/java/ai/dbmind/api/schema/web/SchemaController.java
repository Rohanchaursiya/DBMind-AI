package ai.dbmind.api.schema.web;

import ai.dbmind.api.schema.application.SchemaQueries;
import ai.dbmind.api.schema.application.SchemaSnapshots;
import ai.dbmind.api.schema.application.SchemaSnapshots.EntityFilter;
import ai.dbmind.api.schema.application.SchemaViews;
import ai.dbmind.api.shared.pagination.CursorPage;
import ai.dbmind.api.shared.pagination.PageQuery;
import ai.dbmind.contract.api.SchemaApi;
import ai.dbmind.contract.model.EntityKind;
import ai.dbmind.contract.model.EntityRefInfo;
import ai.dbmind.contract.model.GraphEdge;
import ai.dbmind.contract.model.GraphNode;
import ai.dbmind.contract.model.RecentChanges;
import ai.dbmind.contract.model.RelationshipOrigin;
import ai.dbmind.contract.model.SchemaChangeInfo;
import ai.dbmind.contract.model.SchemaChangePage;
import ai.dbmind.contract.model.SchemaChangeType;
import ai.dbmind.contract.model.SchemaEntityDetail;
import ai.dbmind.contract.model.SchemaEntityPage;
import ai.dbmind.contract.model.SchemaEntitySummary;
import ai.dbmind.contract.model.SchemaFieldInfo;
import ai.dbmind.contract.model.SchemaGraph;
import ai.dbmind.contract.model.SchemaIndexInfo;
import ai.dbmind.contract.model.SchemaRelationshipInfo;
import ai.dbmind.contract.model.SchemaSummary;
import ai.dbmind.contract.model.SnapshotInfo;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SchemaController implements SchemaApi {

    private final SchemaQueries queries;

    SchemaController(SchemaQueries queries) {
        this.queries = queries;
    }

    @Override
    public ResponseEntity<SchemaSummary> getSchemaSummary(UUID workspaceId, UUID connectionId) {
        SchemaViews.Summary summary = queries.summary(workspaceId, connectionId);
        SnapshotInfo snapshot = summary.snapshot()
                .map(s -> new SnapshotInfo(s.id(), s.discoveredAt().atOffset(ZoneOffset.UTC), s.entityCount(),
                        s.relationshipCount(), s.truncated()))
                .orElse(null);
        SchemaViews.ChangeCounts changes = summary.recentChanges();
        return ResponseEntity.ok(new SchemaSummary(connectionId, snapshot,
                new RecentChanges(changes.since().atOffset(ZoneOffset.UTC), changes.total(), changes.breaking())));
    }

    @Override
    public ResponseEntity<SchemaEntityPage> listSchemaEntities(UUID workspaceId, UUID connectionId, String search,
            EntityKind kind, Integer limit, String cursor) {
        CursorPage<SchemaViews.Entity> page = queries.entities(workspaceId, connectionId,
                new EntityFilter(search, kind == null ? null : kind.getValue()), PageQuery.of(limit, cursor));
        return ResponseEntity.ok(new SchemaEntityPage(page.nextCursor(),
                page.items().stream().map(SchemaController::summary).toList()));
    }

    @Override
    public ResponseEntity<SchemaEntityDetail> getSchemaEntity(UUID workspaceId, UUID connectionId, UUID entityId) {
        SchemaViews.EntityDetail detail = queries.entity(workspaceId, connectionId, entityId);
        SchemaViews.Entity e = detail.entity();
        return ResponseEntity.ok(new SchemaEntityDetail(e.id(), e.schema(), e.name(), EntityKind.fromValue(e.kind()),
                e.estimatedRows(), e.sizeBytes(), e.fieldCount(), e.comment(),
                detail.fields().stream().map(SchemaController::field).toList(),
                detail.indexes().stream().map(SchemaController::index).toList(),
                detail.references().stream().map(SchemaController::relation).toList(),
                detail.referencedBy().stream().map(SchemaController::relation).toList()));
    }

    @Override
    public ResponseEntity<SchemaGraph> getSchemaGraph(UUID workspaceId, UUID connectionId) {
        SchemaViews.Graph graph = queries.graph(workspaceId, connectionId);
        return ResponseEntity.ok(new SchemaGraph(
                graph.nodes().stream().map(n -> new GraphNode(n.id(), n.schema(), n.name(),
                        EntityKind.fromValue(n.kind()), n.fieldCount(), n.keyFields())).toList(),
                graph.edges().stream().map(e -> new GraphEdge(e.id(), e.source(), e.target(), e.sourceFields(),
                        e.targetFields(), RelationshipOrigin.fromValue(e.origin()), e.name(),
                        decimal(e.confidence()))).toList(),
                graph.truncated()));
    }

    @Override
    public ResponseEntity<SchemaChangePage> listSchemaChanges(UUID workspaceId, UUID connectionId, OffsetDateTime from,
            OffsetDateTime to, Integer limit, String cursor) {
        CursorPage<SchemaViews.Change> page = queries.changes(workspaceId, connectionId,
                new SchemaSnapshots.ChangeFilter(from == null ? null : from.toInstant(), to == null ? null : to.toInstant()),
                PageQuery.of(limit, cursor));
        return ResponseEntity.ok(new SchemaChangePage(page.nextCursor(), page.items().stream()
                .map(c -> new SchemaChangeInfo(c.id(), c.detectedAt().atOffset(ZoneOffset.UTC), c.snapshotId(),
                        SchemaChangeType.fromValue(c.type()), c.schema(), c.entity(), c.entityId(), c.item(), c.before(),
                        c.after(), c.breaking()))
                .toList()));
    }

    private static SchemaEntitySummary summary(SchemaViews.Entity e) {
        return new SchemaEntitySummary(e.id(), e.schema(), e.name(), EntityKind.fromValue(e.kind()), e.estimatedRows(),
                e.sizeBytes(), e.fieldCount(), e.comment());
    }

    private static SchemaFieldInfo field(SchemaViews.Field f) {
        return new SchemaFieldInfo(f.name(), f.dataType(), f.nullable(), f.primaryKey(), f.defaultValue(), f.comment(),
                f.observedTypes(), decimal(f.frequency()));
    }

    private static SchemaIndexInfo index(SchemaViews.Index i) {
        return new SchemaIndexInfo(i.name(), i.fields(), i.unique(), i.primary(), i.method(), i.definition());
    }

    private static SchemaRelationshipInfo relation(SchemaViews.Relation r) {
        return new SchemaRelationshipInfo(r.id(), r.fields(),
                new EntityRefInfo(r.other().id(), r.other().schema(), r.other().name()), r.otherFields(),
                RelationshipOrigin.fromValue(r.origin()), r.name(), decimal(r.confidence()));
    }

    private static BigDecimal decimal(Double value) {
        return value == null ? null : BigDecimal.valueOf(value);
    }
}
