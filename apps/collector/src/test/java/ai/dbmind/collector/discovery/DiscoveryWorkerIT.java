package ai.dbmind.collector.discovery;

import static org.assertj.core.api.Assertions.assertThat;

import ai.dbmind.core.crypto.CredentialCipher;
import ai.dbmind.core.crypto.SecretCodec;
import com.mongodb.client.MongoClients;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * The collector against real databases: the app database (created with the API's migrations) and a
 * "customer" database to discover.
 */
@SpringBootTest(properties = {"dbmind.collector.scheduling-enabled=false", "dbmind.collector.allow-private-networks=true"})
@Import(DiscoveryWorkerIT.AppDatabase.class)
@Testcontainers
class DiscoveryWorkerIT {

    @Container
    static final PostgreSQLContainer CUSTOMER_DB = new PostgreSQLContainer("postgres:17-alpine");

    @Container
    static final MongoDBContainer CUSTOMER_MONGO = new MongoDBContainer("mongo:8");

    static Path keyset;

    @TestConfiguration(proxyBeanMethods = false)
    static class AppDatabase {

        @Bean
        @ServiceConnection
        PostgreSQLContainer appDatabase() {
            return new PostgreSQLContainer("pgvector/pgvector:pg17");
        }
    }

    @DynamicPropertySource
    static void keysetLocation(DynamicPropertyRegistry registry) throws Exception {
        keyset = Files.createTempFile("collector-test-keyset", ".json");
        Files.writeString(keyset, CredentialCipher.generateDevKeysetJson());
        registry.add("dbmind.collector.credentials-keyset-path", keyset::toString);
    }

    @BeforeAll
    static void createCustomerSchema() throws Exception {
        try (var conn = DriverManager.getConnection(CUSTOMER_DB.getJdbcUrl(), CUSTOMER_DB.getUsername(),
                CUSTOMER_DB.getPassword()); var st = conn.createStatement()) {
            st.execute("""
                    CREATE TABLE customers (id bigint PRIMARY KEY, email text NOT NULL UNIQUE);
                    CREATE TABLE orders (id bigint PRIMARY KEY, customer_id bigint NOT NULL REFERENCES customers (id));
                    CREATE VIEW recent_orders AS SELECT * FROM orders;
                    CREATE ROLE reader LOGIN PASSWORD 'reader-pw';
                    """);
        }
        try (var client = MongoClients.create(CUSTOMER_MONGO.getConnectionString())) {
            var shop = client.getDatabase("shop");
            var userId = new ObjectId();
            shop.getCollection("users").insertOne(new Document("_id", userId).append("email", "a@b.co"));
            shop.getCollection("orders").insertOne(new Document("userId", userId).append("total", 3));
        }
    }

    @Autowired
    DiscoveryWorker worker;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    DataSource dataSource;

    private UUID workspaceId;

    @BeforeEach
    void appSchemaAndTenant() {
        Flyway.configure().dataSource(dataSource)
                .locations("filesystem:../api/src/main/resources/db/migration")
                .load().migrate();
        UUID userId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        workspaceId = UUID.randomUUID();
        jdbc.sql("INSERT INTO users (id, email, display_name, password_hash, email_verified) VALUES (?, ?, 'Ann', 'x', true)")
                .params(userId, userId + "@example.com").update();
        jdbc.sql("INSERT INTO organizations (id, name, created_by) VALUES (?, 'Org', ?)").params(orgId, userId).update();
        jdbc.sql("INSERT INTO workspaces (id, organization_id, name) VALUES (?, ?, ?)")
                .params(workspaceId, orgId, "WS " + workspaceId).update();
    }

    @Test
    void discoversTheDatabaseAndStoresASnapshot() {
        UUID connection = postgresConnection(CUSTOMER_DB.getHost(), "reader-pw");
        UUID run = queueRun(connection);

        assertThat(worker.pollOnce()).isTrue();

        Map<String, Object> result = run(run);
        assertThat(result).containsEntry("status", "SUCCEEDED").containsEntry("entity_count", 3)
                .containsEntry("changed", true);
        UUID snapshot = (UUID) result.get("snapshot_id");
        assertThat(jdbc.sql("SELECT name FROM schema_entities WHERE snapshot_id = ? ORDER BY name")
                .param(snapshot).query(String.class).list()).containsExactly("customers", "orders", "recent_orders");
        assertThat(jdbc.sql("""
                SELECT f.name || ':' || t.name || ':' || r.origin FROM schema_relationships r
                JOIN schema_entities f ON f.id = r.from_entity_id JOIN schema_entities t ON t.id = r.to_entity_id
                WHERE r.snapshot_id = ?""").param(snapshot).query(String.class).list())
                .containsExactly("orders:customers:CONFIRMED");
        assertThat(jdbc.sql("""
                SELECT count(*) FROM schema_fields sf JOIN schema_entities e ON e.id = sf.entity_id
                WHERE e.snapshot_id = ? AND sf.primary_key""").param(snapshot).query(Long.class).single())
                .isEqualTo(2);
        assertThat(jdbc.sql("""
                SELECT v.metric || ':' || v.status FROM database_stat_values v
                JOIN database_stats s ON s.id = v.stats_id WHERE s.run_id = ? AND v.metric IN ('DATABASE_SIZE', 'UPTIME')
                ORDER BY v.metric""").param(run).query(String.class).list())
                .as("statistics are read with the discovery")
                .containsExactly("DATABASE_SIZE:AVAILABLE", "UPTIME:AVAILABLE");
    }

    @Test
    void anUnchangedDatabaseReusesTheLatestSnapshot() {
        UUID connection = postgresConnection(CUSTOMER_DB.getHost(), "reader-pw");
        UUID first = queueRun(connection);
        worker.pollOnce();
        UUID second = queueRun(connection);

        worker.pollOnce();

        assertThat(run(second)).containsEntry("status", "SUCCEEDED").containsEntry("changed", false)
                .containsEntry("snapshot_id", run(first).get("snapshot_id"));
        assertThat(jdbc.sql("SELECT count(*) FROM schema_snapshots WHERE connection_id = ?").param(connection)
                .query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void changesBetweenDiscoveriesAreRecorded() throws Exception {
        UUID connection = postgresConnection(CUSTOMER_DB.getHost(), "reader-pw");
        queueRun(connection);
        worker.pollOnce();
        assertThat(changesOf(connection)).as("the first snapshot is the baseline").isEmpty();

        try (var conn = DriverManager.getConnection(CUSTOMER_DB.getJdbcUrl(), CUSTOMER_DB.getUsername(),
                CUSTOMER_DB.getPassword()); var st = conn.createStatement()) {
            st.execute("""
                    CREATE TABLE invoices (id bigint PRIMARY KEY);
                    ALTER TABLE customers ADD COLUMN phone text;
                    CREATE INDEX customers_phone_idx ON customers (phone);
                    """);
        }
        try {
            UUID run = queueRun(connection);
            worker.pollOnce();

            assertThat(run(run)).containsEntry("changed", true);
            assertThat(changesOf(connection)).containsExactly(
                    "customers:FIELD_ADDED:phone:false",
                    "customers:INDEX_ADDED:customers_phone_idx:false",
                    "invoices:ENTITY_ADDED:null:false");
        } finally {
            try (var conn = DriverManager.getConnection(CUSTOMER_DB.getJdbcUrl(), CUSTOMER_DB.getUsername(),
                    CUSTOMER_DB.getPassword()); var st = conn.createStatement()) {
                st.execute("DROP TABLE invoices; ALTER TABLE customers DROP COLUMN phone;");
            }
        }
    }

    private java.util.List<String> changesOf(UUID connection) {
        return jdbc.sql("""
                SELECT entity_name || ':' || change_type || ':' || coalesce(item, 'null') || ':' || breaking
                FROM schema_changes WHERE connection_id = ? ORDER BY detected_at, position""")
                .param(connection).query(String.class).list();
    }

    @Test
    void aWrongPasswordFailsTheRunWithoutRevealingIt() {
        UUID connection = postgresConnection(CUSTOMER_DB.getHost(), "not-the-password");
        UUID run = queueRun(connection);

        worker.pollOnce();

        assertThat(run(run)).containsEntry("status", "FAILED");
        assertThat((String) run(run).get("error")).contains("28P01").doesNotContain("not-the-password");
    }

    @Test
    void blockedHostsAreNeverContacted() {
        UUID connection = postgresConnection("169.254.169.254", "pw");
        UUID run = queueRun(connection);

        worker.pollOnce();

        assertThat(run(run)).containsEntry("status", "FAILED");
        assertThat((String) run(run).get("error")).contains("not allowed");
    }

    @Test
    void runsLeftRunningByACrashedCollectorAreFailed() {
        UUID connection = postgresConnection(CUSTOMER_DB.getHost(), "reader-pw");
        UUID run = queueRun(connection);
        jdbc.sql("UPDATE discovery_runs SET status = 'RUNNING', started_at = now() - interval '1 hour' WHERE id = ?")
                .param(run).update();

        worker.failStaleRuns();

        assertThat(run(run)).containsEntry("status", "FAILED");
        assertThat((String) run(run).get("error")).contains("interrupted");
    }

    @Test
    void mongoCollectionsAndInferredReferencesAreStored() {
        UUID connection = mongoConnection(CUSTOMER_MONGO.getConnectionString().replace("localhost", CUSTOMER_MONGO.getHost()));
        UUID run = queueRun(connection);

        worker.pollOnce();

        Map<String, Object> result = run(run);
        assertThat(result).containsEntry("status", "SUCCEEDED").containsEntry("entity_count", 2);
        assertThat(jdbc.sql("""
                SELECT f.name || '.' || array_to_string(r.from_fields, ',') || '->' || t.name || ':' || r.origin
                       || ':' || r.confidence
                FROM schema_relationships r
                JOIN schema_entities f ON f.id = r.from_entity_id JOIN schema_entities t ON t.id = r.to_entity_id
                WHERE r.snapshot_id = ?""").param(result.get("snapshot_id")).query(String.class).list())
                .containsExactly("orders.userId->users:INFERRED:1");
        assertThat(jdbc.sql("""
                SELECT f.frequency FROM schema_fields f JOIN schema_entities e ON e.id = f.entity_id
                WHERE e.snapshot_id = ? AND e.name = 'users' AND f.name = 'email'""")
                .param(result.get("snapshot_id")).query(Double.class).single()).isEqualTo(1.0);
    }

    @Test
    void nothingQueuedMeansNothingToDo() {
        while (worker.pollOnce()) {
            // drain runs left by other tests
        }
        assertThat(worker.pollOnce()).isFalse();
    }

    private UUID postgresConnection(String host, String password) {
        UUID id = UUID.randomUUID();
        jdbc.sql("""
                INSERT INTO db_connections (id, workspace_id, name, db_type, environment, host, port, database_name,
                                            username, tls_enabled, credentials_encrypted)
                VALUES (?, ?, ?, 'POSTGRESQL', 'TEST', ?, ?, ?, 'reader', false, ?)""")
                .params(id, workspaceId, "DB " + id, host, CUSTOMER_DB.getFirstMappedPort(),
                        CUSTOMER_DB.getDatabaseName(), seal(id, password))
                .update();
        return id;
    }

    private UUID mongoConnection(String connectionString) {
        UUID id = UUID.randomUUID();
        jdbc.sql("""
                INSERT INTO db_connections (id, workspace_id, name, db_type, environment, host, database_name,
                                            tls_enabled, credentials_encrypted)
                VALUES (?, ?, ?, 'MONGODB', 'TEST', 'mongo', 'shop', false, ?)""")
                .params(id, workspaceId, "Mongo " + id, sealConnectionString(id, connectionString))
                .update();
        return id;
    }

    private static byte[] sealConnectionString(UUID connectionId, String uri) {
        try {
            var plaintext = SecretCodec.encode(new SecretCodec.Secret(SecretCodec.Kind.CONNECTION_STRING, uri));
            return CredentialCipher.fromKeysetFile(keyset)
                    .encrypt(plaintext.getBytes(StandardCharsets.UTF_8), connectionId.toString());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private UUID queueRun(UUID connection) {
        UUID id = UUID.randomUUID();
        jdbc.sql("""
                INSERT INTO discovery_runs (id, workspace_id, connection_id, status, trigger, queued_at)
                VALUES (?, ?, ?, 'QUEUED', 'MANUAL', now())""").params(id, workspaceId, connection).update();
        return id;
    }

    private Map<String, Object> run(UUID id) {
        return jdbc.sql("SELECT status, entity_count, changed, snapshot_id, error FROM discovery_runs WHERE id = ?")
                .param(id).query().singleRow();
    }

    private static byte[] seal(UUID connectionId, String password) {
        try {
            var plaintext = SecretCodec.encode(new SecretCodec.Secret(SecretCodec.Kind.PASSWORD, password));
            return CredentialCipher.fromKeysetFile(keyset)
                    .encrypt(plaintext.getBytes(StandardCharsets.UTF_8), connectionId.toString());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
