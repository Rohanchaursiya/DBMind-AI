package ai.dbmind.adapter.postgres;

import ai.dbmind.adapter.spi.schema.EntityKind;
import ai.dbmind.adapter.spi.schema.EntityRef;
import ai.dbmind.adapter.spi.schema.SchemaEntity;
import ai.dbmind.adapter.spi.schema.SchemaField;
import ai.dbmind.adapter.spi.schema.SchemaIndex;
import ai.dbmind.adapter.spi.schema.SchemaModel;
import ai.dbmind.adapter.spi.schema.SchemaRelationship;
import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reads structure from {@code pg_catalog}, one schema at a time so that a database with thousands
 * of tables never produces one enormous result set. Catalogs are readable by every role, so a
 * read-only account sees the full structure even of tables it cannot SELECT from.
 */
final class PostgresSchemaReader {

    /** Upper bound per database; beyond it the model is marked truncated. */
    static final int MAX_ENTITIES = 10_000;

    private static final String USER_SCHEMAS = """
            SELECT n.oid, n.nspname FROM pg_namespace n
            WHERE n.nspname NOT IN ('pg_catalog', 'information_schema')
              AND n.nspname NOT LIKE 'pg\\_toast%' AND n.nspname NOT LIKE 'pg\\_temp%'
            ORDER BY n.nspname""";

    // Left out: partitions (their partitioned parent represents them) and objects created by
    // extensions such as pg_stat_statements, which are not part of the application's schema.
    private static final String RELATIONS = """
            SELECT c.oid, c.relname, c.relkind, c.reltuples::bigint AS estimated_rows,
                   CASE WHEN c.relkind IN ('r', 'p', 'm') THEN pg_total_relation_size(c.oid) END AS size_bytes,
                   obj_description(c.oid, 'pg_class') AS comment
            FROM pg_class c
            WHERE c.relnamespace = ? AND c.relkind IN ('r', 'p', 'v', 'm', 'f') AND NOT c.relispartition
              AND NOT EXISTS (SELECT 1 FROM pg_depend d
                              WHERE d.classid = 'pg_class'::regclass AND d.objid = c.oid AND d.deptype = 'e')
            ORDER BY c.relname""";

    private static final String COLUMNS = """
            SELECT a.attrelid, a.attname, format_type(a.atttypid, a.atttypmod) AS data_type, a.attnotnull,
                   pg_get_expr(d.adbin, d.adrelid) AS default_value, col_description(a.attrelid, a.attnum) AS comment
            FROM pg_attribute a
            JOIN pg_class c ON c.oid = a.attrelid
            LEFT JOIN pg_attrdef d ON d.adrelid = a.attrelid AND d.adnum = a.attnum
            WHERE c.relnamespace = ? AND a.attnum > 0 AND NOT a.attisdropped
            ORDER BY a.attrelid, a.attnum""";

    private static final String PRIMARY_KEY_COLUMNS = """
            SELECT con.conrelid, a.attname
            FROM pg_constraint con
            JOIN pg_attribute a ON a.attrelid = con.conrelid AND a.attnum = ANY (con.conkey)
            WHERE con.contype = 'p' AND con.connamespace = ?""";

    private static final String INDEXES = """
            SELECT i.indrelid, ic.relname AS index_name, i.indisunique, i.indisprimary, am.amname,
                   pg_get_indexdef(i.indexrelid) AS definition,
                   ARRAY(SELECT a.attname
                         FROM unnest(i.indkey::int2[]) WITH ORDINALITY AS k(attnum, ord)
                         JOIN pg_attribute a ON a.attrelid = i.indrelid AND a.attnum = k.attnum
                         ORDER BY k.ord) AS columns
            FROM pg_index i
            JOIN pg_class ic ON ic.oid = i.indexrelid
            JOIN pg_class t ON t.oid = i.indrelid
            JOIN pg_am am ON am.oid = ic.relam
            WHERE t.relnamespace = ?
            ORDER BY ic.relname""";

    private static final String FOREIGN_KEYS = """
            SELECT con.conname, sn.nspname AS from_schema, s.relname AS from_table,
                   tn.nspname AS to_schema, t.relname AS to_table,
                   ARRAY(SELECT a.attname FROM unnest(con.conkey) WITH ORDINALITY AS k(attnum, ord)
                         JOIN pg_attribute a ON a.attrelid = con.conrelid AND a.attnum = k.attnum
                         ORDER BY k.ord) AS from_columns,
                   ARRAY(SELECT a.attname FROM unnest(con.confkey) WITH ORDINALITY AS k(attnum, ord)
                         JOIN pg_attribute a ON a.attrelid = con.confrelid AND a.attnum = k.attnum
                         ORDER BY k.ord) AS to_columns
            FROM pg_constraint con
            JOIN pg_class s ON s.oid = con.conrelid
            JOIN pg_namespace sn ON sn.oid = s.relnamespace
            JOIN pg_class t ON t.oid = con.confrelid
            JOIN pg_namespace tn ON tn.oid = t.relnamespace
            WHERE con.contype = 'f' AND NOT s.relispartition
            ORDER BY con.conname""";

    private final Connection connection;

    PostgresSchemaReader(Connection connection) {
        this.connection = connection;
    }

    SchemaModel read() throws SQLException {
        var entities = new ArrayList<SchemaEntity>();
        var included = new HashSet<EntityRef>();
        boolean truncated = false;

        for (var schema : schemas()) {
            List<SchemaEntity> inSchema = readSchema(schema);
            int room = MAX_ENTITIES - entities.size();
            if (inSchema.size() > room) {
                entities.addAll(inSchema.subList(0, room));
                truncated = true;
                break;
            }
            entities.addAll(inSchema);
        }
        entities.forEach(entity -> included.add(entity.ref()));

        List<SchemaRelationship> relationships = foreignKeys().stream()
                .filter(fk -> included.contains(fk.from()) && included.contains(fk.to()))
                .toList();
        return new SchemaModel(entities, relationships, truncated);
    }

    private record Namespace(long oid, String name) {}

    private List<Namespace> schemas() throws SQLException {
        var schemas = new ArrayList<Namespace>();
        try (var statement = connection.prepareStatement(USER_SCHEMAS); var rows = statement.executeQuery()) {
            while (rows.next()) {
                schemas.add(new Namespace(rows.getLong(1), rows.getString(2)));
            }
        }
        return schemas;
    }

    private List<SchemaEntity> readSchema(Namespace schema) throws SQLException {
        Map<Long, List<SchemaField>> fieldsByTable = new HashMap<>();
        Map<Long, Set<String>> primaryKeys = primaryKeyColumns(schema.oid());
        try (var statement = prepare(COLUMNS, schema.oid()); var rows = statement.executeQuery()) {
            while (rows.next()) {
                long table = rows.getLong("attrelid");
                String name = rows.getString("attname");
                fieldsByTable.computeIfAbsent(table, k -> new ArrayList<>()).add(SchemaField.column(name,
                        rows.getString("data_type"), !rows.getBoolean("attnotnull"), rows.getString("default_value"),
                        primaryKeys.getOrDefault(table, Set.of()).contains(name), rows.getString("comment")));
            }
        }

        Map<Long, List<SchemaIndex>> indexesByTable = new HashMap<>();
        try (var statement = prepare(INDEXES, schema.oid()); var rows = statement.executeQuery()) {
            while (rows.next()) {
                indexesByTable.computeIfAbsent(rows.getLong("indrelid"), k -> new ArrayList<>()).add(new SchemaIndex(
                        rows.getString("index_name"), strings(rows.getArray("columns")), rows.getBoolean("indisunique"),
                        rows.getBoolean("indisprimary"), rows.getString("amname"), rows.getString("definition")));
            }
        }

        var entities = new ArrayList<SchemaEntity>();
        try (var statement = prepare(RELATIONS, schema.oid()); var rows = statement.executeQuery()) {
            while (rows.next()) {
                long oid = rows.getLong("oid");
                long estimate = rows.getLong("estimated_rows");
                long size = rows.getLong("size_bytes");
                boolean sizeKnown = !rows.wasNull();
                entities.add(new SchemaEntity(
                        new EntityRef(schema.name(), rows.getString("relname")),
                        kind(rows.getString("relkind")),
                        estimate < 0 ? null : estimate, // -1: never analyzed
                        sizeKnown ? size : null,
                        rows.getString("comment"),
                        fieldsByTable.getOrDefault(oid, List.of()),
                        indexesByTable.getOrDefault(oid, List.of())));
            }
        }
        return entities;
    }

    private Map<Long, Set<String>> primaryKeyColumns(long schemaOid) throws SQLException {
        Map<Long, Set<String>> columns = new HashMap<>();
        try (var statement = prepare(PRIMARY_KEY_COLUMNS, schemaOid); var rows = statement.executeQuery()) {
            while (rows.next()) {
                columns.computeIfAbsent(rows.getLong(1), k -> new HashSet<>()).add(rows.getString(2));
            }
        }
        return columns;
    }

    private List<SchemaRelationship> foreignKeys() throws SQLException {
        var relationships = new ArrayList<SchemaRelationship>();
        try (var statement = connection.prepareStatement(FOREIGN_KEYS); var rows = statement.executeQuery()) {
            while (rows.next()) {
                relationships.add(SchemaRelationship.foreignKey(rows.getString("conname"),
                        new EntityRef(rows.getString("from_schema"), rows.getString("from_table")),
                        strings(rows.getArray("from_columns")),
                        new EntityRef(rows.getString("to_schema"), rows.getString("to_table")),
                        strings(rows.getArray("to_columns"))));
            }
        }
        return relationships;
    }

    private PreparedStatement prepare(String sql, long schemaOid) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        statement.setLong(1, schemaOid);
        return statement;
    }

    private static List<String> strings(Array array) throws SQLException {
        return array == null ? List.of() : List.of((String[]) array.getArray());
    }

    private static EntityKind kind(String relkind) {
        return switch (relkind) {
            case "p" -> EntityKind.PARTITIONED_TABLE;
            case "v" -> EntityKind.VIEW;
            case "m" -> EntityKind.MATERIALIZED_VIEW;
            case "f" -> EntityKind.FOREIGN_TABLE;
            default -> EntityKind.TABLE;
        };
    }
}
