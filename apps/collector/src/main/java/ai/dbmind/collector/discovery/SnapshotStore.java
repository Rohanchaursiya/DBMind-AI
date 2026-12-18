package ai.dbmind.collector.discovery;

import ai.dbmind.adapter.spi.schema.EntityKind;
import ai.dbmind.adapter.spi.schema.EntityRef;
import ai.dbmind.adapter.spi.schema.RelationshipOrigin;
import ai.dbmind.adapter.spi.schema.SchemaChange;
import ai.dbmind.adapter.spi.schema.SchemaEntity;
import ai.dbmind.adapter.spi.schema.SchemaField;
import ai.dbmind.adapter.spi.schema.SchemaIndex;
import ai.dbmind.adapter.spi.schema.SchemaModel;
import ai.dbmind.adapter.spi.schema.SchemaRelationship;
import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.sql.DataSource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.stereotype.Component;

/** Writes snapshots into the normalised schema_* tables, with JDBC batches (schemas can be large). */
@Component
class SnapshotStore {

    record Latest(UUID snapshotId, String fingerprint) {}

    private final JdbcClient jdbc;
    private final DataSource dataSource;

    SnapshotStore(JdbcClient jdbc, DataSource dataSource) {
        this.jdbc = jdbc;
        this.dataSource = dataSource;
    }

    Optional<Latest> latest(UUID connectionId) {
        return jdbc.sql("""
                SELECT id, fingerprint FROM schema_snapshots WHERE connection_id = ?
                ORDER BY discovered_at DESC LIMIT 1""")
                .param(connectionId)
                .query((rs, row) -> new Latest(rs.getObject("id", UUID.class), rs.getString("fingerprint")))
                .optional();
    }

    /** Must run inside a transaction: the snapshot is written completely or not at all. */
    UUID save(UUID connectionId, SchemaModel model, String fingerprint, Instant now) {
        UUID snapshotId = UUID.randomUUID();
        jdbc.sql("""
                INSERT INTO schema_snapshots (id, connection_id, discovered_at, fingerprint, entity_count,
                                              relationship_count, truncated)
                VALUES (?, ?, ?, ?, ?, ?, ?)""")
                .params(snapshotId, connectionId, Timestamp.from(now), fingerprint, model.entities().size(),
                        model.relationships().size(), model.truncated())
                .update();

        Connection connection = DataSourceUtils.getConnection(dataSource);
        try {
            Map<EntityRef, UUID> entityIds = insertEntities(connection, snapshotId, model.entities());
            insertFields(connection, model.entities(), entityIds);
            insertIndexes(connection, model.entities(), entityIds);
            insertRelationships(connection, snapshotId, model.relationships(), entityIds);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not store the snapshot", e);
        } finally {
            DataSourceUtils.releaseConnection(connection, dataSource);
        }
        return snapshotId;
    }

    /** Rebuilds a stored snapshot as a model, to compare it with a new discovery. */
    SchemaModel load(UUID snapshotId) {
        Map<UUID, EntityRef> refs = new HashMap<>();
        Map<UUID, List<SchemaField>> fields = new HashMap<>();
        Map<UUID, List<SchemaIndex>> indexes = new HashMap<>();
        jdbc.sql("""
                SELECT f.entity_id, f.name, f.data_type, f.nullable, f.default_value, f.primary_key, f.comment,
                       f.observed_types, f.frequency
                FROM schema_fields f JOIN schema_entities e ON e.id = f.entity_id
                WHERE e.snapshot_id = ? ORDER BY f.entity_id, f.position""")
                .param(snapshotId)
                .query((rs, row) -> {
                    double frequency = rs.getDouble("frequency");
                    Double nullableFrequency = rs.wasNull() ? null : frequency;
                    fields.computeIfAbsent(rs.getObject("entity_id", UUID.class), k -> new ArrayList<>())
                            .add(new SchemaField(rs.getString("name"), rs.getString("data_type"),
                                    rs.getBoolean("nullable"), rs.getString("default_value"),
                                    rs.getBoolean("primary_key"), rs.getString("comment"),
                                    List.of((String[]) rs.getArray("observed_types").getArray()), nullableFrequency));
                    return null;
                })
                .list();
        jdbc.sql("""
                SELECT i.entity_id, i.name, i.fields, i.is_unique, i.is_primary, i.method, i.definition
                FROM schema_indexes i JOIN schema_entities e ON e.id = i.entity_id WHERE e.snapshot_id = ?""")
                .param(snapshotId)
                .query((rs, row) -> {
                    indexes.computeIfAbsent(rs.getObject("entity_id", UUID.class), k -> new ArrayList<>())
                            .add(new SchemaIndex(rs.getString("name"), List.of((String[]) rs.getArray("fields").getArray()),
                                    rs.getBoolean("is_unique"), rs.getBoolean("is_primary"), rs.getString("method"),
                                    rs.getString("definition")));
                    return null;
                })
                .list();
        List<SchemaEntity> entities = jdbc.sql("""
                SELECT id, schema_name, name, kind, estimated_rows, size_bytes, comment
                FROM schema_entities WHERE snapshot_id = ?""")
                .param(snapshotId)
                .query((rs, row) -> {
                    UUID id = rs.getObject("id", UUID.class);
                    EntityRef ref = new EntityRef(rs.getString("schema_name"), rs.getString("name"));
                    refs.put(id, ref);
                    return new SchemaEntity(ref, EntityKind.valueOf(rs.getString("kind")),
                            (Long) rs.getObject("estimated_rows"), (Long) rs.getObject("size_bytes"),
                            rs.getString("comment"), fields.getOrDefault(id, List.of()),
                            indexes.getOrDefault(id, List.of()));
                })
                .list();
        List<SchemaRelationship> relationships = jdbc.sql("""
                SELECT from_entity_id, from_fields, to_entity_id, to_fields, origin, name, confidence
                FROM schema_relationships WHERE snapshot_id = ?""")
                .param(snapshotId)
                .query((rs, row) -> {
                    double confidence = rs.getDouble("confidence");
                    return new SchemaRelationship(refs.get(rs.getObject("from_entity_id", UUID.class)),
                            List.of((String[]) rs.getArray("from_fields").getArray()),
                            refs.get(rs.getObject("to_entity_id", UUID.class)),
                            List.of((String[]) rs.getArray("to_fields").getArray()),
                            RelationshipOrigin.valueOf(rs.getString("origin")), rs.getString("name"),
                            rs.wasNull() ? null : confidence);
                })
                .list();
        return new SchemaModel(entities, relationships, false);
    }

    /** Must run inside the transaction that saved {@code snapshotId}. */
    void saveChanges(UUID connectionId, UUID snapshotId, UUID previousSnapshotId, List<SchemaChange> changes,
            Instant now) {
        Connection connection = DataSourceUtils.getConnection(dataSource);
        try (PreparedStatement insert = connection.prepareStatement("""
                INSERT INTO schema_changes (id, connection_id, snapshot_id, previous_snapshot_id, detected_at,
                                            change_type, schema_name, entity_name, item, before_value, after_value,
                                            breaking, position)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""")) {
            int position = 0;
            for (SchemaChange change : changes) {
                insert.setObject(1, UUID.randomUUID());
                insert.setObject(2, connectionId);
                insert.setObject(3, snapshotId);
                insert.setObject(4, previousSnapshotId);
                insert.setTimestamp(5, Timestamp.from(now));
                insert.setString(6, change.type().name());
                insert.setString(7, change.entity().schema());
                insert.setString(8, change.entity().name());
                insert.setString(9, change.item());
                insert.setString(10, change.before());
                insert.setString(11, change.after());
                insert.setBoolean(12, change.breaking());
                insert.setInt(13, position++);
                insert.addBatch();
            }
            insert.executeBatch();
        } catch (SQLException e) {
            throw new IllegalStateException("Could not store schema changes", e);
        } finally {
            DataSourceUtils.releaseConnection(connection, dataSource);
        }
    }

    private static Map<EntityRef, UUID> insertEntities(Connection connection, UUID snapshotId,
            List<SchemaEntity> entities) throws SQLException {
        Map<EntityRef, UUID> ids = new HashMap<>();
        try (PreparedStatement insert = connection.prepareStatement("""
                INSERT INTO schema_entities (id, snapshot_id, schema_name, name, kind, estimated_rows, size_bytes,
                                             comment, field_count)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""")) {
            for (SchemaEntity entity : entities) {
                UUID id = UUID.randomUUID();
                ids.put(entity.ref(), id);
                insert.setObject(1, id);
                insert.setObject(2, snapshotId);
                insert.setString(3, entity.ref().schema());
                insert.setString(4, entity.ref().name());
                insert.setString(5, entity.kind().name());
                setLong(insert, 6, entity.estimatedRows());
                setLong(insert, 7, entity.sizeBytes());
                insert.setString(8, entity.comment());
                insert.setInt(9, entity.fields().size());
                insert.addBatch();
            }
            insert.executeBatch();
        }
        return ids;
    }

    private static void insertFields(Connection connection, List<SchemaEntity> entities, Map<EntityRef, UUID> ids)
            throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement("""
                INSERT INTO schema_fields (entity_id, position, name, data_type, nullable, default_value,
                                           primary_key, comment, observed_types, frequency)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""")) {
            for (SchemaEntity entity : entities) {
                int position = 0;
                for (SchemaField field : entity.fields()) {
                    insert.setObject(1, ids.get(entity.ref()));
                    insert.setInt(2, position++);
                    insert.setString(3, field.name());
                    insert.setString(4, field.dataType());
                    insert.setBoolean(5, field.nullable());
                    insert.setString(6, field.defaultValue());
                    insert.setBoolean(7, field.primaryKey());
                    insert.setString(8, field.comment());
                    insert.setArray(9, textArray(connection, field.observedTypes()));
                    if (field.frequency() == null) {
                        insert.setNull(10, Types.DOUBLE);
                    } else {
                        insert.setDouble(10, field.frequency());
                    }
                    insert.addBatch();
                }
            }
            insert.executeBatch();
        }
    }

    private static void insertIndexes(Connection connection, List<SchemaEntity> entities, Map<EntityRef, UUID> ids)
            throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement("""
                INSERT INTO schema_indexes (entity_id, name, fields, is_unique, is_primary, method, definition)
                VALUES (?, ?, ?, ?, ?, ?, ?)""")) {
            for (SchemaEntity entity : entities) {
                for (SchemaIndex index : entity.indexes()) {
                    insert.setObject(1, ids.get(entity.ref()));
                    insert.setString(2, index.name());
                    insert.setArray(3, textArray(connection, index.fields()));
                    insert.setBoolean(4, index.unique());
                    insert.setBoolean(5, index.primary());
                    insert.setString(6, index.method());
                    insert.setString(7, index.definition());
                    insert.addBatch();
                }
            }
            insert.executeBatch();
        }
    }

    private static void insertRelationships(Connection connection, UUID snapshotId,
            List<SchemaRelationship> relationships, Map<EntityRef, UUID> ids) throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement("""
                INSERT INTO schema_relationships (id, snapshot_id, from_entity_id, from_fields, to_entity_id,
                                                  to_fields, origin, name, confidence)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""")) {
            for (SchemaRelationship relationship : relationships) {
                UUID from = ids.get(relationship.from());
                UUID to = ids.get(relationship.to());
                if (from == null || to == null) {
                    continue; // points outside what was discovered (e.g. truncated)
                }
                insert.setObject(1, UUID.randomUUID());
                insert.setObject(2, snapshotId);
                insert.setObject(3, from);
                insert.setArray(4, textArray(connection, relationship.fromFields()));
                insert.setObject(5, to);
                insert.setArray(6, textArray(connection, relationship.toFields()));
                insert.setString(7, relationship.origin().name());
                insert.setString(8, relationship.name());
                if (relationship.confidence() == null) {
                    insert.setNull(9, Types.DOUBLE);
                } else {
                    insert.setDouble(9, relationship.confidence());
                }
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    private static Array textArray(Connection connection, List<String> values) throws SQLException {
        return connection.createArrayOf("text", values.toArray());
    }

    private static void setLong(PreparedStatement statement, int index, Long value) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.BIGINT);
        } else {
            statement.setLong(index, value);
        }
    }
}
