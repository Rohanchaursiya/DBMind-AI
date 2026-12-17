package ai.dbmind.adapter.spi.schema;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class SchemaModelTest {

    private static final EntityRef ORDERS = new EntityRef("public", "orders");
    private static final EntityRef CUSTOMERS = new EntityRef("public", "customers");

    @Test
    void fingerprintIgnoresOrderAndVolatileStatistics() {
        var a = new SchemaModel(List.of(entity(ORDERS, 100L), entity(CUSTOMERS, 5L)), List.of(fk()), false);
        var b = new SchemaModel(List.of(entity(CUSTOMERS, 999L), entity(ORDERS, 1L)), List.of(fk()), false);

        assertThat(a.fingerprint()).isEqualTo(b.fingerprint());
    }

    @Test
    void fingerprintChangesWithTheStructure() {
        var before = new SchemaModel(List.of(entity(ORDERS, 1L)), List.of(), false);
        var withColumn = new SchemaModel(List.of(new SchemaEntity(ORDERS, EntityKind.TABLE, 1L, null, null,
                List.of(SchemaField.column("id", "bigint", false, null, true, null),
                        SchemaField.column("note", "text", true, null, false, null)),
                List.of())), List.of(), false);

        assertThat(withColumn.fingerprint()).isNotEqualTo(before.fingerprint());
    }

    private static SchemaEntity entity(EntityRef ref, long rows) {
        return new SchemaEntity(ref, EntityKind.TABLE, rows, rows * 100, null,
                List.of(SchemaField.column("id", "bigint", false, null, true, null)),
                List.of(new SchemaIndex(ref.name() + "_pkey", List.of("id"), true, true, "btree", null)));
    }

    private static SchemaRelationship fk() {
        return SchemaRelationship.foreignKey("orders_customer_fk", ORDERS, List.of("customer_id"), CUSTOMERS,
                List.of("id"));
    }
}
