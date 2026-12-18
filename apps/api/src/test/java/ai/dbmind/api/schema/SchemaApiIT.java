package ai.dbmind.api.schema;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import ai.dbmind.api.CapturedMailConfiguration;
import ai.dbmind.api.SignedInUsers;
import ai.dbmind.api.SignedInUsers.SignedIn;
import ai.dbmind.api.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Reads a snapshot seeded the way the collector stores one. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, CapturedMailConfiguration.class, SignedInUsers.class})
class SchemaApiIT {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    SignedInUsers users;

    @Autowired
    JdbcClient jdbc;

    private SignedIn ann;
    private String workspace;
    private String connection;
    private UUID customers;
    private UUID orders;

    @BeforeEach
    void connectionWithASnapshot() {
        ann = users.create("Ann");
        workspace = id(mvc.post().uri("/api/v1/workspaces").with(csrf()).cookie(ann.accessCookie())
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"WS %s\"}".formatted(UUID.randomUUID()))
                .exchange());
        connection = id(mvc.post().uri("/api/v1/workspaces/{w}/connections", workspace).with(csrf())
                .cookie(ann.accessCookie()).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Shop","environment":"TEST","settings":{"type":"POSTGRESQL","host":"db.internal",
                         "port":5432,"databaseName":"shop","username":"reader","password":"pw"}}""")
                .exchange());
    }

    @Test
    void beforeTheFirstDiscoveryThereIsNoSnapshot() {
        assertThat(get("/schema")).hasStatusOk().bodyJson().doesNotHavePath("$.snapshot");
        assertThat(get("/schema/graph")).hasStatusOk().bodyJson().extractingPath("$.nodes").asArray().isEmpty();
        assertThat(get("/schema/entities")).hasStatusOk().bodyJson().extractingPath("$.items").asArray().isEmpty();
    }

    @Test
    void summarisesTheLatestSnapshot() {
        seed();

        assertThat(get("/schema")).hasStatusOk().bodyJson()
                .hasPathSatisfying("$.snapshot.entityCount", n -> assertThat(n).isEqualTo(4))
                .hasPathSatisfying("$.snapshot.relationshipCount", n -> assertThat(n).isEqualTo(2))
                .hasPathSatisfying("$.snapshot.truncated", t -> assertThat(t).isEqualTo(false));
    }

    @Test
    void pagesSearchesAndFiltersEntities() {
        seed();

        MvcTestResult first = get("/schema/entities?limit=2");
        assertThat(first).bodyJson().extractingPath("$.items[*].name").asArray()
                .containsExactly("events", "customers");
        String cursor = JsonPath.read(body(first), "$.nextCursor");
        assertThat(get("/schema/entities?limit=2&cursor=" + cursor)).bodyJson().extractingPath("$.items[*].name")
                .asArray().containsExactly("order_totals", "orders");

        assertThat(get("/schema/entities?search=ORD")).bodyJson().extractingPath("$.items[*].name").asArray()
                .containsExactly("order_totals", "orders");
        assertThat(get("/schema/entities?kind=VIEW")).bodyJson().extractingPath("$.items[*].name").asArray()
                .containsExactly("order_totals");
        assertThat(get("/schema/entities?search=%25")).as("LIKE wildcards are matched literally")
                .bodyJson().extractingPath("$.items").asArray().isEmpty();
    }

    @Test
    void entityDetailsShowFieldsIndexesAndRelationshipsBothWays() {
        seed();

        MvcTestResult orderDetail = get("/schema/entities/" + orders);
        assertThat(orderDetail).hasStatusOk().bodyJson()
                .hasPathSatisfying("$.fields[*].name", f -> assertThat(f).asArray().containsExactly("id", "customer_id"))
                .hasPathSatisfying("$.fields[0].primaryKey", pk -> assertThat(pk).isEqualTo(true))
                // Optional values are absent, not null: a Postgres column has no sampling frequency.
                .doesNotHavePath("$.fields[0].frequency")
                .doesNotHavePath("$.comment")
                .hasPathSatisfying("$.indexes[0].name", n -> assertThat(n).isEqualTo("orders_pkey"))
                .hasPathSatisfying("$.references[0].other.name", n -> assertThat(n).isEqualTo("customers"))
                .hasPathSatisfying("$.references[0].fromFields[0]", f -> assertThat(f).isEqualTo("customer_id"))
                .hasPathSatisfying("$.references[0].origin", o -> assertThat(o).isEqualTo("CONFIRMED"));

        assertThat(get("/schema/entities/" + customers)).bodyJson()
                .hasPathSatisfying("$.referencedBy[*].other.name", n -> assertThat(n).asArray()
                        .containsExactlyInAnyOrder("orders", "events"))
                .hasPathSatisfying("$.referencedBy[?(@.origin == 'INFERRED')].confidence",
                        c -> assertThat(c).asArray().containsExactly(0.9));
    }

    @Test
    void graphHasNodesWithKeyFieldsAndEdgesWithTheirOrigin() {
        seed();

        MvcTestResult graph = get("/schema/graph");
        assertThat(graph).hasStatusOk().bodyJson()
                .hasPathSatisfying("$.nodes", n -> assertThat(n).asArray().hasSize(4))
                .hasPathSatisfying("$.edges[*].origin", o -> assertThat(o).asArray()
                        .containsExactlyInAnyOrder("CONFIRMED", "INFERRED"))
                .hasPathSatisfying("$.truncated", t -> assertThat(t).isEqualTo(false));
        List<String> orderKeys = JsonPath.read(body(graph), "$.nodes[?(@.name == 'orders')].keyFields[*]");
        assertThat(orderKeys).containsExactly("id", "customer_id");
    }

    @Test
    void changesAreListedNewestFirstPagedAndLinkedToCurrentEntities() {
        seed();
        UUID snapshot = jdbc.sql("SELECT id FROM schema_snapshots WHERE connection_id = ?")
                .param(UUID.fromString(connection)).query(UUID.class).single();
        change(snapshot, "2026-12-10T10:00:00Z", 0, "ENTITY_ADDED", "orders", null, false);
        change(snapshot, "2026-12-12T10:00:00Z", 0, "FIELD_ADDED", "customers", "email", false);
        change(snapshot, "2026-12-12T10:00:00Z", 1, "ENTITY_REMOVED", "legacy_users", null, true);

        MvcTestResult first = get("/schema/changes?limit=2");
        assertThat(first).hasStatusOk().bodyJson()
                .hasPathSatisfying("$.items[*].type", t -> assertThat(t).asArray()
                        .containsExactly("FIELD_ADDED", "ENTITY_REMOVED"))
                .hasPathSatisfying("$.items[0].entityId", id -> assertThat(id).isEqualTo(customers.toString()))
                .hasPathSatisfying("$.items[1].breaking", b -> assertThat(b).isEqualTo(true))
                .doesNotHavePath("$.items[1].entityId"); // removed: nothing to open
        String cursor = JsonPath.read(body(first), "$.nextCursor");
        assertThat(get("/schema/changes?limit=2&cursor=" + cursor)).bodyJson()
                .extractingPath("$.items[*].type").asArray().containsExactly("ENTITY_ADDED");

        assertThat(get("/schema/changes?from=2026-12-11T00:00:00Z")).bodyJson()
                .extractingPath("$.items").asArray().hasSize(2);
        assertThat(get("/schema/changes?to=2026-12-11T00:00:00Z")).bodyJson()
                .extractingPath("$.items[*].entity").asArray().containsExactly("orders");
    }

    private void change(UUID snapshot, String at, int position, String type, String entity, String item,
            boolean breaking) {
        jdbc.sql("""
                INSERT INTO schema_changes (id, connection_id, snapshot_id, detected_at, change_type, schema_name,
                                            entity_name, item, breaking, position)
                VALUES (?, ?, ?, ?::timestamptz, ?, 'public', ?, ?, ?, ?)""")
                .params(UUID.randomUUID(), UUID.fromString(connection), snapshot, at, type, entity, item, breaking,
                        position)
                .update();
    }

    @Test
    void theSummaryCountsChangesOfTheLastSevenDays() {
        assertThat(get("/schema")).bodyJson()
                .hasPathSatisfying("$.recentChanges.total", n -> assertThat(n).isEqualTo(0))
                .hasPathSatisfying("$.recentChanges.breaking", n -> assertThat(n).isEqualTo(0));

        seed();
        UUID snapshot = jdbc.sql("SELECT id FROM schema_snapshots WHERE connection_id = ?")
                .param(UUID.fromString(connection)).query(UUID.class).single();
        java.time.Instant now = java.time.Instant.now();
        change(snapshot, now.minus(java.time.Duration.ofDays(1)).toString(), 0, "FIELD_REMOVED", "orders", "note", true);
        change(snapshot, now.minus(java.time.Duration.ofDays(2)).toString(), 0, "FIELD_ADDED", "orders", "note", false);
        change(snapshot, now.minus(java.time.Duration.ofDays(10)).toString(), 0, "ENTITY_ADDED", "orders", null, false);

        MvcTestResult summary = get("/schema");
        assertThat(summary).bodyJson()
                .hasPathSatisfying("$.recentChanges.total", n -> assertThat(n).isEqualTo(2))
                .hasPathSatisfying("$.recentChanges.breaking", n -> assertThat(n).isEqualTo(1));
        java.time.Instant weekAgo = now.minus(java.time.Duration.ofDays(7));
        assertThat(java.time.Instant.parse(JsonPath.read(body(summary), "$.recentChanges.since")))
                .isBetween(weekAgo.minusSeconds(60), weekAgo.plusSeconds(60));
    }

    @Test
    void schemasAreInvisibleOutsideTheirWorkspace() {
        seed();
        SignedIn mallory = users.create("Mallory");

        assertThat(mvc.get().uri("/api/v1/workspaces/{w}/connections/{c}/schema/graph", workspace, connection)
                .cookie(mallory.accessCookie())).hasStatus(404);
        assertThat(get("/schema/entities/" + UUID.randomUUID())).hasStatus(404)
                .bodyJson().extractingPath("$.code").isEqualTo("schema.entity_not_found");
    }

    /** customers <- orders (FK), customers <~ events (inferred), plus a view. Two schemas: app and public. */
    private void seed() {
        UUID snapshot = UUID.randomUUID();
        jdbc.sql("""
                INSERT INTO schema_snapshots (id, connection_id, discovered_at, fingerprint, entity_count,
                                              relationship_count, truncated)
                VALUES (?, ?, now(), 'fp', 4, 2, false)""").params(snapshot, UUID.fromString(connection)).update();
        customers = entity(snapshot, "public", "customers", "TABLE", "id", "email");
        orders = entity(snapshot, "public", "orders", "TABLE", "id", "customer_id");
        entity(snapshot, "public", "order_totals", "VIEW", "order_id");
        UUID events = entity(snapshot, "app", "events", "COLLECTION", "_id", "customerId");
        jdbc.sql("""
                INSERT INTO schema_indexes (entity_id, name, fields, is_unique, is_primary, method)
                VALUES (?, 'orders_pkey', '{id}', true, true, 'btree')""").param(orders).update();
        relationship(snapshot, orders, "customer_id", customers, "CONFIRMED", null);
        relationship(snapshot, events, "customerId", customers, "INFERRED", 0.9);
    }

    private UUID entity(UUID snapshot, String schema, String name, String kind, String... fields) {
        UUID id = UUID.randomUUID();
        jdbc.sql("""
                INSERT INTO schema_entities (id, snapshot_id, schema_name, name, kind, field_count)
                VALUES (?, ?, ?, ?, ?, ?)""").params(id, snapshot, schema, name, kind, fields.length).update();
        for (int i = 0; i < fields.length; i++) {
            jdbc.sql("""
                    INSERT INTO schema_fields (entity_id, position, name, data_type, nullable, primary_key)
                    VALUES (?, ?, ?, 'bigint', false, ?)""").params(id, i, fields[i], i == 0).update();
        }
        return id;
    }

    private void relationship(UUID snapshot, UUID from, String field, UUID to, String origin, Double confidence) {
        jdbc.sql("""
                INSERT INTO schema_relationships (id, snapshot_id, from_entity_id, from_fields, to_entity_id,
                                                  to_fields, origin, confidence)
                VALUES (?, ?, ?, ARRAY[?], ?, '{id}', ?, ?)""")
                .params(UUID.randomUUID(), snapshot, from, field, to, origin, confidence).update();
    }

    private MvcTestResult get(String path) {
        return mvc.get().uri("/api/v1/workspaces/" + workspace + "/connections/" + connection + path)
                .cookie(ann.accessCookie()).exchange();
    }

    private static String body(MvcTestResult result) {
        try {
            return result.getResponse().getContentAsString();
        } catch (java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String id(MvcTestResult result) {
        return JsonPath.read(body(result), "$.id");
    }
}
