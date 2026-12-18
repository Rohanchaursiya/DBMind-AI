package ai.dbmind.adapter.spi.schema;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import ai.dbmind.adapter.spi.schema.SchemaChange.Type;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SchemaDiffTest {

    private static final EntityRef ORDERS = new EntityRef("public", "orders");
    private static final EntityRef CUSTOMERS = new EntityRef("public", "customers");

    private static final SchemaField ID = SchemaField.column("id", "bigint", false, null, true, null);
    private static final SchemaField CUSTOMER_ID = SchemaField.column("customer_id", "bigint", false, null, false, null);
    private static final SchemaField STATUS = SchemaField.column("status", "text", false, "'PENDING'::text", false, null);
    private static final SchemaIndex PKEY = new SchemaIndex("orders_pkey", List.of("id"), true, true, "btree", null);

    @Test
    void identicalStructuresHaveNoChanges() {
        assertThat(SchemaDiff.between(shop(), shop())).isEmpty();
    }

    @Test
    void entitiesAddedAndRemoved() {
        var before = shop();
        var after = new SchemaModel(List.of(orders(ID, CUSTOMER_ID, STATUS), table(new EntityRef("public", "invoices"), ID)),
                List.of(), false);

        assertThat(SchemaDiff.between(before, after))
                .extracting(SchemaChange::type, c -> c.entity().name())
                .containsExactly(
                        tuple(Type.ENTITY_REMOVED, "customers"),
                        tuple(Type.ENTITY_ADDED, "invoices"),
                        tuple(Type.RELATIONSHIP_REMOVED, "orders"));
    }

    @Test
    void fieldChangesAreDetailed() {
        var retyped = SchemaField.column("customer_id", "uuid", false, null, false, null);
        var nowOptional = SchemaField.column("status", "text", true, null, false, null);
        var added = SchemaField.column("note", "text", true, null, false, null);
        var before = new SchemaModel(List.of(orders(ID, CUSTOMER_ID, STATUS)), List.of(), false);
        var after = new SchemaModel(List.of(orders(ID, retyped, nowOptional, added)), List.of(), false);

        List<SchemaChange> changes = SchemaDiff.between(before, after);

        assertThat(changes).extracting(SchemaChange::type, SchemaChange::item, SchemaChange::before, SchemaChange::after)
                .containsExactly(
                        tuple(Type.FIELD_ADDED, "note", null, "text"),
                        tuple(Type.FIELD_TYPE_CHANGED, "customer_id", "bigint", "uuid"),
                        tuple(Type.FIELD_NULLABILITY_CHANGED, "status", "not null", "nullable"),
                        tuple(Type.FIELD_DEFAULT_CHANGED, "status", "'PENDING'::text", null));
    }

    @Test
    void breakingChangesAreFlagged() {
        var becameRequired = new SchemaChange(Type.FIELD_NULLABILITY_CHANGED, ORDERS, "note", "nullable", "not null");
        var becameOptional = new SchemaChange(Type.FIELD_NULLABILITY_CHANGED, ORDERS, "note", "not null", "nullable");

        assertThat(new SchemaChange(Type.FIELD_REMOVED, ORDERS, "note", "text", null).breaking()).isTrue();
        assertThat(new SchemaChange(Type.FIELD_TYPE_CHANGED, ORDERS, "id", "int", "bigint").breaking()).isTrue();
        assertThat(new SchemaChange(Type.ENTITY_REMOVED, ORDERS, null, "TABLE", null).breaking()).isTrue();
        assertThat(becameRequired.breaking()).isTrue();
        assertThat(becameOptional.breaking()).isFalse();
        assertThat(new SchemaChange(Type.FIELD_ADDED, ORDERS, "note", null, "text").breaking()).isFalse();
    }

    @Test
    void indexesAddedRemovedAndChanged() {
        var statusIndex = new SchemaIndex("orders_status_idx", List.of("status"), false, false, "btree", null);
        var widened = new SchemaIndex("orders_status_idx", List.of("status", "id"), false, false, "btree", null);
        var before = new SchemaModel(List.of(new SchemaEntity(ORDERS, EntityKind.TABLE, null, null, null,
                List.of(ID, STATUS), List.of(PKEY, statusIndex))), List.of(), false);
        var after = new SchemaModel(List.of(new SchemaEntity(ORDERS, EntityKind.TABLE, null, null, null,
                List.of(ID, STATUS), List.of(widened))), List.of(), false);

        assertThat(SchemaDiff.between(before, after))
                .extracting(SchemaChange::type, SchemaChange::item, SchemaChange::after)
                .containsExactly(
                        tuple(Type.INDEX_REMOVED, "orders_pkey", null),
                        tuple(Type.INDEX_CHANGED, "orders_status_idx", "(status, id)"));
    }

    @Test
    void relationshipsAreDescribedReadably() {
        var after = shop();
        var before = new SchemaModel(after.entities(), List.of(), false);

        assertThat(SchemaDiff.between(before, after)).singleElement().satisfies(change -> {
            assertThat(change.type()).isEqualTo(Type.RELATIONSHIP_ADDED);
            assertThat(change.entity()).isEqualTo(ORDERS);
            assertThat(change.item()).isEqualTo("customer_id → public.customers(id)");
            assertThat(change.after()).isEqualTo("CONFIRMED");
        });
    }

    @Test
    void samplingNoiseInDocumentsIsNotAChange() {
        var users = new EntityRef("shop", "users");
        var email = new SchemaField("email", "string", false, null, false, null, List.of("string"), 1.0);
        var rare = new SchemaField("legacy", "bool", true, null, false, null, List.of("bool"), 0.01);
        var emailSometimesNull = new SchemaField("email", "string", true, null, false, null, List.of("string", "null"), 0.98);
        var plan = new SchemaField("plan", "string", true, null, false, null, List.of("string"), 0.3);
        var retyped = new SchemaField("email", "object", false, null, false, null, List.of("object"), 1.0);

        var before = collection(users, email, rare);
        assertThat(SchemaDiff.between(before, collection(users, emailSometimesNull))).isEmpty();
        assertThat(SchemaDiff.between(before, collection(users, email, plan)))
                .extracting(SchemaChange::type, SchemaChange::item).containsExactly(
                        tuple(Type.FIELD_ADDED, "plan"));
        assertThat(SchemaDiff.between(before, collection(users, retyped)))
                .extracting(SchemaChange::type).containsExactly(Type.FIELD_TYPE_CHANGED);
    }

    private static SchemaModel shop() {
        return new SchemaModel(List.of(orders(ID, CUSTOMER_ID, STATUS), table(CUSTOMERS, ID)),
                List.of(SchemaRelationship.foreignKey("orders_customer_fk", ORDERS, List.of("customer_id"), CUSTOMERS,
                        List.of("id"))),
                false);
    }

    private static SchemaEntity orders(SchemaField... fields) {
        return new SchemaEntity(ORDERS, EntityKind.TABLE, 10L, 100L, null, List.of(fields), List.of(PKEY));
    }

    private static SchemaEntity table(EntityRef ref, SchemaField... fields) {
        return new SchemaEntity(ref, EntityKind.TABLE, null, null, null, List.of(fields), List.of());
    }

    private static SchemaModel collection(EntityRef ref, SchemaField... fields) {
        return new SchemaModel(List.of(new SchemaEntity(ref, EntityKind.COLLECTION, null, null, null,
                new ArrayList<>(List.of(fields)), List.of())), List.of(), false);
    }
}
