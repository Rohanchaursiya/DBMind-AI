package ai.dbmind.api.schema.infrastructure;

import ai.dbmind.api.schema.application.SchemaSnapshots;
import ai.dbmind.api.schema.application.SchemaViews;
import ai.dbmind.api.schema.application.SchemaViews.Change;
import ai.dbmind.api.schema.application.SchemaViews.Edge;
import ai.dbmind.api.schema.application.SchemaViews.Entity;
import ai.dbmind.api.schema.application.SchemaViews.EntityDetail;
import ai.dbmind.api.schema.application.SchemaViews.EntityRef;
import ai.dbmind.api.schema.application.SchemaViews.Field;
import ai.dbmind.api.schema.application.SchemaViews.Graph;
import ai.dbmind.api.schema.application.SchemaViews.Index;
import ai.dbmind.api.schema.application.SchemaViews.Node;
import ai.dbmind.api.schema.application.SchemaViews.Relation;
import ai.dbmind.api.schema.application.SchemaViews.Snapshot;
import ai.dbmind.api.shared.pagination.CursorPage;
import ai.dbmind.api.shared.pagination.PageQuery;
import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** SQL over the schema_* tables the collector writes. */
@Repository
class JdbcSchemaSnapshots implements SchemaSnapshots {

    /** Separates schema and name inside a cursor; cannot occur in identifiers. */
    private static final String CURSOR_SEPARATOR = "\u001f";

    /**
     * Byte order, independent of the database's locale: the same order in ORDER BY and in the cursor
     * comparison, so paging never skips or repeats rows.
     */
    private static final String NAME_ORDER = "e.schema_name COLLATE \"C\", e.name COLLATE \"C\"";

    private static final String ENTITY_COLUMNS =
            "e.id, e.schema_name, e.name, e.kind, e.estimated_rows, e.size_bytes, e.field_count, e.comment";

    private final JdbcClient jdbc;

    JdbcSchemaSnapshots(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Snapshot> latest(UUID connectionId) {
        return jdbc.sql("""
                SELECT id, discovered_at, entity_count, relationship_count, truncated FROM schema_snapshots
                WHERE connection_id = ? ORDER BY discovered_at DESC LIMIT 1""")
                .param(connectionId)
                .query((rs, row) -> new Snapshot(rs.getObject("id", UUID.class),
                        rs.getTimestamp("discovered_at").toInstant(), rs.getInt("entity_count"),
                        rs.getInt("relationship_count"), rs.getBoolean("truncated")))
                .optional();
    }

    @Override
    public CursorPage<Entity> entities(UUID snapshotId, EntityFilter filter, PageQuery page) {
        var sql = new StringBuilder("SELECT " + ENTITY_COLUMNS + " FROM schema_entities e WHERE e.snapshot_id = :snapshot");
        var params = new HashMap<String, Object>();
        params.put("snapshot", snapshotId);
        if (filter.search() != null && !filter.search().isBlank()) {
            sql.append(" AND e.name ILIKE :search ESCAPE '\\'");
            params.put("search", "%" + escapeLike(filter.search().strip()) + "%");
        }
        if (filter.kind() != null) {
            sql.append(" AND e.kind = :kind");
            params.put("kind", filter.kind());
        }
        if (page.cursor() != null) {
            String[] position = page.cursor().split(CURSOR_SEPARATOR, 2);
            sql.append(" AND (e.schema_name COLLATE \"C\", e.name COLLATE \"C\") > (:afterSchema, :afterName)");
            params.put("afterSchema", position[0]);
            params.put("afterName", position.length > 1 ? position[1] : "");
        }
        sql.append(" ORDER BY ").append(NAME_ORDER).append(" LIMIT :fetch");
        params.put("fetch", page.fetchSize());

        List<Entity> rows = jdbc.sql(sql.toString()).params(params).query(JdbcSchemaSnapshots::entity).list();
        return CursorPage.from(rows, page, row -> row.schema() + CURSOR_SEPARATOR + row.name());
    }

    @Override
    public Optional<EntityDetail> entity(UUID connectionId, UUID entityId) {
        Optional<Entity> entity = jdbc.sql("""
                SELECT %s FROM schema_entities e JOIN schema_snapshots s ON s.id = e.snapshot_id
                WHERE e.id = ? AND s.connection_id = ?""".formatted(ENTITY_COLUMNS))
                .params(entityId, connectionId)
                .query(JdbcSchemaSnapshots::entity)
                .optional();
        return entity.map(found -> new EntityDetail(found, fields(entityId), indexes(entityId),
                relations(entityId, true), relations(entityId, false)));
    }

    @Override
    public Graph graph(UUID snapshotId, int maxNodes) {
        List<Entity> entities = jdbc.sql("""
                SELECT %s FROM schema_entities e WHERE e.snapshot_id = ?
                ORDER BY %s LIMIT ?""".formatted(ENTITY_COLUMNS, NAME_ORDER))
                .params(snapshotId, maxNodes + 1)
                .query(JdbcSchemaSnapshots::entity)
                .list();
        boolean truncated = entities.size() > maxNodes;
        List<Entity> shown = truncated ? entities.subList(0, maxNodes) : entities;
        Set<UUID> ids = new LinkedHashSet<>();
        shown.forEach(e -> ids.add(e.id()));

        List<Edge> edges = jdbc.sql("""
                SELECT id, from_entity_id, to_entity_id, from_fields, to_fields, origin, name, confidence
                FROM schema_relationships WHERE snapshot_id = ?""")
                .param(snapshotId)
                .query((rs, row) -> new Edge(rs.getObject("id", UUID.class), rs.getObject("from_entity_id", UUID.class),
                        rs.getObject("to_entity_id", UUID.class), strings(rs.getArray("from_fields")),
                        strings(rs.getArray("to_fields")), rs.getString("origin"), rs.getString("name"),
                        nullableDouble(rs, "confidence")))
                .list()
                .stream()
                .filter(edge -> ids.contains(edge.source()) && ids.contains(edge.target()))
                .toList();

        // Key fields: primary keys, plus the fields relationships start from.
        Map<UUID, Set<String>> keyFields = new HashMap<>();
        jdbc.sql("""
                SELECT f.entity_id, f.name FROM schema_fields f JOIN schema_entities e ON e.id = f.entity_id
                WHERE e.snapshot_id = ? AND f.primary_key ORDER BY f.entity_id, f.position""")
                .param(snapshotId)
                .query((rs, row) -> Map.entry(rs.getObject(1, UUID.class), rs.getString(2)))
                .list()
                .forEach(e -> keyFields.computeIfAbsent(e.getKey(), k -> new LinkedHashSet<>()).add(e.getValue()));
        edges.forEach(edge -> keyFields.computeIfAbsent(edge.source(), k -> new LinkedHashSet<>())
                .addAll(edge.sourceFields()));

        List<Node> nodes = shown.stream()
                .map(e -> new Node(e.id(), e.schema(), e.name(), e.kind(), e.fieldCount(),
                        List.copyOf(keyFields.getOrDefault(e.id(), Set.of()))))
                .toList();
        return new Graph(nodes, edges, truncated);
    }

    @Override
    public CursorPage<Change> changes(UUID connectionId, ChangeFilter filter, PageQuery page) {
        var sql = new StringBuilder("""
                SELECT c.id, c.detected_at, c.snapshot_id, c.change_type, c.schema_name, c.entity_name, c.item,
                       c.before_value, c.after_value, c.breaking, c.position, current_entity.id AS entity_id
                FROM schema_changes c
                LEFT JOIN schema_entities current_entity
                       ON current_entity.snapshot_id = (SELECT id FROM schema_snapshots WHERE connection_id = :connection
                                                        ORDER BY discovered_at DESC LIMIT 1)
                      AND current_entity.schema_name = c.schema_name AND current_entity.name = c.entity_name
                WHERE c.connection_id = :connection""");
        var params = new HashMap<String, Object>();
        params.put("connection", connectionId);
        if (filter.from() != null) {
            sql.append(" AND c.detected_at >= :from");
            params.put("from", java.sql.Timestamp.from(filter.from()));
        }
        if (filter.to() != null) {
            sql.append(" AND c.detected_at < :to");
            params.put("to", java.sql.Timestamp.from(filter.to()));
        }
        if (page.cursor() != null) {
            // Newest first; within one detection, in the order the diff produced.
            String[] position = page.cursor().split(CURSOR_SEPARATOR, 3);
            sql.append(" AND (c.detected_at < :afterAt")
                    .append(" OR (c.detected_at = :afterAt AND (c.position, c.id) > (:afterPosition, :afterId)))");
            params.put("afterAt", java.sql.Timestamp.from(java.time.Instant.parse(position[0])));
            params.put("afterPosition", Integer.parseInt(position[1]));
            params.put("afterId", UUID.fromString(position[2]));
        }
        sql.append(" ORDER BY c.detected_at DESC, c.position, c.id LIMIT :fetch");
        params.put("fetch", page.fetchSize());

        List<Change> rows = jdbc.sql(sql.toString()).params(params)
                .query((rs, row) -> new Change(rs.getObject("id", UUID.class), rs.getTimestamp("detected_at").toInstant(),
                        rs.getObject("snapshot_id", UUID.class), rs.getString("change_type"), rs.getString("schema_name"),
                        rs.getString("entity_name"), rs.getObject("entity_id", UUID.class), rs.getString("item"),
                        rs.getString("before_value"), rs.getString("after_value"), rs.getBoolean("breaking"),
                        rs.getInt("position")))
                .list();
        return CursorPage.from(rows, page, change -> change.detectedAt() + CURSOR_SEPARATOR + change.position()
                + CURSOR_SEPARATOR + change.id());
    }

    @Override
    public SchemaViews.ChangeCounts changeCounts(UUID connectionId, java.time.Instant since) {
        return jdbc.sql("""
                SELECT count(*), count(*) FILTER (WHERE breaking)
                FROM schema_changes WHERE connection_id = ? AND detected_at >= ?""")
                .params(connectionId, java.sql.Timestamp.from(since))
                .query((rs, row) -> new SchemaViews.ChangeCounts(since, rs.getInt(1), rs.getInt(2)))
                .single();
    }

    private List<Field> fields(UUID entityId) {
        return jdbc.sql("""
                SELECT name, data_type, nullable, primary_key, default_value, comment, observed_types, frequency
                FROM schema_fields WHERE entity_id = ? ORDER BY position""")
                .param(entityId)
                .query((rs, row) -> new Field(rs.getString("name"), rs.getString("data_type"),
                        rs.getBoolean("nullable"), rs.getBoolean("primary_key"), rs.getString("default_value"),
                        rs.getString("comment"), strings(rs.getArray("observed_types")),
                        nullableDouble(rs, "frequency")))
                .list();
    }

    private List<Index> indexes(UUID entityId) {
        return jdbc.sql("""
                SELECT name, fields, is_unique, is_primary, method, definition
                FROM schema_indexes WHERE entity_id = ? ORDER BY is_primary DESC, name""")
                .param(entityId)
                .query((rs, row) -> new Index(rs.getString("name"), strings(rs.getArray("fields")),
                        rs.getBoolean("is_unique"), rs.getBoolean("is_primary"), rs.getString("method"),
                        rs.getString("definition")))
                .list();
    }

    /** @param outgoing true: this entity's references; false: references pointing at it */
    private List<Relation> relations(UUID entityId, boolean outgoing) {
        String self = outgoing ? "from" : "to";
        String other = outgoing ? "to" : "from";
        return jdbc.sql("""
                SELECT r.id, r.%1$s_fields AS own_fields, r.%2$s_fields AS other_fields, r.origin, r.name,
                       r.confidence, o.id AS other_id, o.schema_name AS other_schema, o.name AS other_name
                FROM schema_relationships r JOIN schema_entities o ON o.id = r.%2$s_entity_id
                WHERE r.%1$s_entity_id = ? ORDER BY o.schema_name, o.name""".formatted(self, other))
                .param(entityId)
                .query((rs, row) -> new Relation(rs.getObject("id", UUID.class), strings(rs.getArray("own_fields")),
                        new EntityRef(rs.getObject("other_id", UUID.class), rs.getString("other_schema"),
                                rs.getString("other_name")),
                        strings(rs.getArray("other_fields")), rs.getString("origin"), rs.getString("name"),
                        nullableDouble(rs, "confidence")))
                .list();
    }

    private static Entity entity(ResultSet rs, int row) throws SQLException {
        return new Entity(rs.getObject("id", UUID.class), rs.getString("schema_name"), rs.getString("name"),
                rs.getString("kind"), (Long) rs.getObject("estimated_rows"), (Long) rs.getObject("size_bytes"),
                rs.getInt("field_count"), rs.getString("comment"));
    }

    private static List<String> strings(Array array) throws SQLException {
        return array == null ? List.of() : new ArrayList<>(List.of((String[]) array.getArray()));
    }

    private static Double nullableDouble(ResultSet rs, String column) throws SQLException {
        double value = rs.getDouble(column);
        return rs.wasNull() ? null : value;
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
