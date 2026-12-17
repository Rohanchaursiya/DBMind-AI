package ai.dbmind.adapter.mongodb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.dbmind.adapter.spi.ConnectionConfig;
import ai.dbmind.adapter.spi.DatabaseType;
import ai.dbmind.adapter.spi.DiscoveryException;
import ai.dbmind.adapter.spi.schema.EntityKind;
import ai.dbmind.adapter.spi.schema.RelationshipOrigin;
import ai.dbmind.adapter.spi.schema.SchemaEntity;
import ai.dbmind.adapter.spi.schema.SchemaField;
import ai.dbmind.adapter.spi.schema.SchemaModel;
import com.mongodb.client.MongoClients;
import com.mongodb.client.model.IndexOptions;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

@Testcontainers
class MongoSchemaDiscoveryIT {

    @Container
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:8");

    private static SchemaModel model;

    @BeforeAll
    static void seedAndDiscover() {
        try (var client = MongoClients.create(MONGO.getConnectionString())) {
            var shop = client.getDatabase("shop");
            var userIds = new ArrayList<ObjectId>();
            var users = IntStream.range(0, 200).mapToObj(i -> {
                var id = new ObjectId();
                userIds.add(id);
                var user = new Document("_id", id).append("email", "user" + i + "@example.com")
                        .append("profile", new Document("name", "User " + i).append("tags", i % 2 == 0 ? List.of() : List.of("beta")));
                if (i % 4 == 0) {
                    user.append("plan", "pro"); // in a quarter of the documents
                }
                return user;
            }).toList();
            shop.getCollection("users").insertMany(users);
            shop.getCollection("users").createIndex(new Document("email", 1), new IndexOptions().unique(true));

            shop.getCollection("orders").insertMany(IntStream.range(0, 300).mapToObj(i -> new Document()
                    .append("userId", userIds.get(i % userIds.size()))
                    // Points at nothing: a name-based guess that the data does not support.
                    .append("couponId", new ObjectId())
                    .append("items", List.of(new Document("sku", "SKU-" + i % 5).append("qty", 1 + i % 3)))
                    .append("total", i % 10 == 0 ? (Object) String.valueOf(i * 3) : (Object) (i * 3)))
                    .toList());
            shop.getCollection("coupons").insertOne(new Document("code", "WELCOME"));
            shop.getCollection("orders").createIndex(new Document("userId", 1));
            shop.getCollection("articles").insertOne(new Document("title", "Hello").append("body", "World"));
            shop.getCollection("articles").createIndex(new Document("title", "text"));
            shop.createView("big_orders", "orders", List.of(new Document("$match", new Document("total", new Document("$gt", 100)))));
        }
        model = new MongoAdapter().discoverSchema(new ConnectionConfig(DatabaseType.MONGODB, null, 0, "shop", null,
                null, false, MONGO.getConnectionString()));
    }

    @Test
    void findsCollectionsAndViews() {
        assertThat(model.entities()).extracting(e -> e.ref().name())
                .containsExactly("articles", "big_orders", "coupons", "orders", "users");
        assertThat(entity("big_orders").kind()).isEqualTo(EntityKind.VIEW);
        assertThat(entity("users").kind()).isEqualTo(EntityKind.COLLECTION);
        assertThat(entity("users").estimatedRows()).isEqualTo(200);
        assertThat(entity("users").ref().schema()).isEqualTo("shop");
    }

    @Test
    void infersNestedFieldsArraysAndFrequencies() {
        SchemaEntity users = entity("users");

        assertThat(users.fields()).extracting(SchemaField::name)
                .containsExactly("_id", "email", "plan", "profile", "profile.name", "profile.tags");
        assertThat(field(users, "_id").primaryKey()).isTrue();
        assertThat(field(users, "_id").dataType()).isEqualTo("objectId");
        assertThat(field(users, "profile").dataType()).isEqualTo("object");
        assertThat(field(users, "profile.tags").dataType()).isEqualTo("array");
        assertThat(field(users, "email").frequency()).isEqualTo(1.0);
        assertThat(field(users, "email").nullable()).isFalse();
        assertThat(field(users, "plan").frequency()).isEqualTo(0.25);
        assertThat(field(users, "plan").nullable()).as("missing from most documents").isTrue();
        assertThat(field(entity("orders"), "items.sku").dataType()).as("fields inside array elements")
                .isEqualTo("string");
    }

    @Test
    void reportsInconsistentTypes() {
        SchemaField total = field(entity("orders"), "total");

        assertThat(total.dataType()).isEqualTo("int");
        assertThat(total.observedTypes()).containsExactly("int", "string");
    }

    @Test
    void readsIndexes() {
        assertThat(entity("users").indexes()).anySatisfy(index -> {
            assertThat(index.name()).isEqualTo("email_1");
            assertThat(index.unique()).isTrue();
            assertThat(index.fields()).containsExactly("email");
        });
        assertThat(entity("users").indexes()).anySatisfy(index -> assertThat(index.primary()).isTrue());
        assertThat(entity("articles").indexes()).anySatisfy(index -> assertThat(index.method()).isEqualTo("text"));
    }

    @Test
    void infersReferencesOnlyWhenTheDataAgrees() {
        assertThat(model.relationships()).singleElement().satisfies(reference -> {
            assertThat(reference.from().name()).isEqualTo("orders");
            assertThat(reference.fromFields()).containsExactly("userId");
            assertThat(reference.to().name()).isEqualTo("users");
            assertThat(reference.toFields()).containsExactly("_id");
            assertThat(reference.origin()).isEqualTo(RelationshipOrigin.INFERRED);
            assertThat(reference.confidence()).isEqualTo(1.0);
        });
    }

    @Test
    void rediscoveringGivesTheSameFingerprint() {
        SchemaModel again = new MongoAdapter().discoverSchema(new ConnectionConfig(DatabaseType.MONGODB, null, 0,
                "shop", null, null, false, MONGO.getConnectionString()));

        assertThat(again.fingerprint()).isEqualTo(model.fingerprint());
    }

    @Test
    void unreachableServersRaiseADiscoveryError() {
        var unreachable = new ConnectionConfig(DatabaseType.MONGODB, null, 0, "shop", null, null, false,
                "mongodb://127.0.0.1:1/?serverSelectionTimeoutMS=500");

        assertThatThrownBy(() -> new MongoAdapter().discoverSchema(unreachable)).isInstanceOf(DiscoveryException.class);
    }

    @Test
    void referenceNamesAreMatchedToCollections() {
        assertThat(MongoSchemaReader.referenceName("userId")).isEqualTo("user");
        assertThat(MongoSchemaReader.referenceName("author.customer_id")).isEqualTo("customer");
        assertThat(MongoSchemaReader.stem("Categories")).isEqualTo("category");
        assertThat(MongoSchemaReader.stem("addresses")).isEqualTo("address");
        assertThat(MongoSchemaReader.stem("users")).isEqualTo(MongoSchemaReader.stem("user"));
    }

    private static SchemaEntity entity(String name) {
        return model.entities().stream().filter(e -> e.ref().name().equals(name)).findFirst().orElseThrow();
    }

    private static SchemaField field(SchemaEntity entity, String name) {
        return entity.fields().stream().filter(f -> f.name().equals(name)).findFirst().orElseThrow();
    }
}
