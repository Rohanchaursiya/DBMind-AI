package ai.dbmind.adapter.postgres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.dbmind.adapter.spi.ConnectionConfig;
import ai.dbmind.adapter.spi.DatabaseType;
import ai.dbmind.adapter.spi.DiscoveryException;
import ai.dbmind.adapter.spi.schema.EntityKind;
import ai.dbmind.adapter.spi.schema.EntityRef;
import ai.dbmind.adapter.spi.schema.RelationshipOrigin;
import ai.dbmind.adapter.spi.schema.SchemaEntity;
import ai.dbmind.adapter.spi.schema.SchemaModel;
import java.sql.DriverManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class PostgresSchemaDiscoveryIT {

    @Container
    static final PostgreSQLContainer PG = new PostgreSQLContainer("postgres:17-alpine");

    private static SchemaModel model;

    @BeforeAll
    static void createSchemaAndDiscover() throws Exception {
        try (var conn = DriverManager.getConnection(PG.getJdbcUrl(), PG.getUsername(), PG.getPassword());
                var st = conn.createStatement()) {
            st.execute("""
                    CREATE SCHEMA billing;
                    CREATE TABLE public.customers (
                        id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                        email text NOT NULL UNIQUE,
                        created_at timestamptz NOT NULL DEFAULT now());
                    COMMENT ON TABLE public.customers IS 'People who buy things';
                    COMMENT ON COLUMN public.customers.email IS 'Login and contact address';
                    CREATE TABLE public.orders (
                        id bigint PRIMARY KEY,
                        customer_id bigint NOT NULL REFERENCES public.customers (id),
                        status varchar(20) NOT NULL DEFAULT 'PENDING');
                    CREATE INDEX orders_lower_status_idx ON public.orders (lower(status));
                    CREATE TABLE public.order_items (
                        order_id bigint REFERENCES public.orders (id),
                        line integer,
                        quantity integer NOT NULL,
                        PRIMARY KEY (order_id, line));
                    CREATE TABLE billing.invoices (
                        id bigint PRIMARY KEY,
                        order_id bigint NOT NULL CONSTRAINT invoices_order_fk REFERENCES public.orders (id));
                    CREATE VIEW public.open_orders AS SELECT * FROM public.orders WHERE status = 'PENDING';
                    CREATE MATERIALIZED VIEW public.order_counts AS SELECT customer_id, count(*) FROM public.orders GROUP BY 1;
                    CREATE TABLE public.events (id bigint, at date NOT NULL) PARTITION BY RANGE (at);
                    CREATE TABLE public.events_2026 PARTITION OF public.events FOR VALUES FROM ('2026-01-01') TO ('2027-01-01');
                    -- Extension objects (two views here) are not part of the application's schema.
                    CREATE EXTENSION pg_stat_statements;
                    -- A read-only account that cannot read any rows still sees the structure.
                    CREATE ROLE reader LOGIN PASSWORD 'reader';
                    """);
        }
        model = new PostgresAdapter().discoverSchema(new ConnectionConfig(DatabaseType.POSTGRESQL, PG.getHost(),
                PG.getFirstMappedPort(), PG.getDatabaseName(), "reader", "reader".toCharArray(), false, null));
    }

    @Test
    void findsTablesViewsAndPartitionedTablesAcrossSchemasButNotExtensionObjects() {
        assertThat(model.entities()).extracting(SchemaEntity::ref).containsExactlyInAnyOrder(
                ref("billing", "invoices"), ref("public", "customers"), ref("public", "orders"),
                ref("public", "order_items"), ref("public", "open_orders"), ref("public", "order_counts"),
                ref("public", "events"));
        assertThat(entity("public", "open_orders").kind()).isEqualTo(EntityKind.VIEW);
        assertThat(entity("public", "order_counts").kind()).isEqualTo(EntityKind.MATERIALIZED_VIEW);
        assertThat(entity("public", "events").kind()).as("partitions are represented by their parent")
                .isEqualTo(EntityKind.PARTITIONED_TABLE);
        assertThat(model.truncated()).isFalse();
    }

    @Test
    void readsColumnsWithTypesKeysDefaultsAndComments() {
        SchemaEntity customers = entity("public", "customers");

        assertThat(customers.comment()).isEqualTo("People who buy things");
        assertThat(customers.fields()).extracting("name").containsExactly("id", "email", "created_at");
        var email = customers.fields().get(1);
        assertThat(email.dataType()).isEqualTo("text");
        assertThat(email.nullable()).isFalse();
        assertThat(email.comment()).isEqualTo("Login and contact address");
        assertThat(customers.fields().get(0).primaryKey()).isTrue();
        assertThat(customers.fields().get(2).defaultValue()).isEqualTo("now()");
        assertThat(entity("public", "orders").fields().get(2).dataType()).isEqualTo("character varying(20)");
        assertThat(entity("public", "order_items").fields())
                .filteredOn("primaryKey", true).extracting("name").containsExactly("order_id", "line");
    }

    @Test
    void readsIndexesIncludingExpressions() {
        var orders = entity("public", "orders");

        assertThat(orders.indexes()).anySatisfy(index -> {
            assertThat(index.name()).isEqualTo("orders_pkey");
            assertThat(index.primary()).isTrue();
            assertThat(index.fields()).containsExactly("id");
        });
        assertThat(orders.indexes()).anySatisfy(index -> {
            assertThat(index.name()).isEqualTo("orders_lower_status_idx");
            assertThat(index.fields()).as("expression index has no plain columns").isEmpty();
            assertThat(index.definition()).contains("lower");
        });
        assertThat(entity("public", "customers").indexes())
                .anySatisfy(index -> assertThat(index.unique() && index.fields().equals(java.util.List.of("email"))).isTrue());
    }

    @Test
    void foreignKeysAreConfirmedRelationshipsIncludingAcrossSchemas() {
        assertThat(model.relationships()).allSatisfy(r -> assertThat(r.origin()).isEqualTo(RelationshipOrigin.CONFIRMED));
        assertThat(model.relationships()).anySatisfy(r -> {
            assertThat(r.from()).isEqualTo(ref("billing", "invoices"));
            assertThat(r.fromFields()).containsExactly("order_id");
            assertThat(r.to()).isEqualTo(ref("public", "orders"));
            assertThat(r.name()).isEqualTo("invoices_order_fk");
        });
        assertThat(model.relationships()).extracting(r -> r.from().name() + "->" + r.to().name())
                .contains("orders->customers", "order_items->orders");
    }

    @Test
    void rediscoveringAnUnchangedDatabaseGivesTheSameFingerprint() {
        SchemaModel again = new PostgresAdapter().discoverSchema(new ConnectionConfig(DatabaseType.POSTGRESQL,
                PG.getHost(), PG.getFirstMappedPort(), PG.getDatabaseName(), "reader", "reader".toCharArray(), false,
                null));

        assertThat(again.fingerprint()).isEqualTo(model.fingerprint());
    }

    @Test
    void unreachableDatabasesRaiseADiscoveryError() {
        var wrong = new ConnectionConfig(DatabaseType.POSTGRESQL, PG.getHost(), PG.getFirstMappedPort(),
                PG.getDatabaseName(), "reader", "nope".toCharArray(), false, null);

        assertThatThrownBy(() -> new PostgresAdapter().discoverSchema(wrong))
                .isInstanceOf(DiscoveryException.class)
                .hasMessageContaining("28P01");
    }

    private static SchemaEntity entity(String schema, String name) {
        return model.entities().stream().filter(e -> e.ref().equals(ref(schema, name))).findFirst().orElseThrow();
    }

    private static EntityRef ref(String schema, String name) {
        return new EntityRef(schema, name);
    }
}
