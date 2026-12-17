package ai.dbmind.adapter.mongodb;

import static org.assertj.core.api.Assertions.assertThat;

import ai.dbmind.adapter.spi.Capability;
import ai.dbmind.adapter.spi.ConnectionConfig;
import ai.dbmind.adapter.spi.DatabaseType;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

@Testcontainers
class MongoAdapterIT {

    @Container
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:8");

    private final MongoAdapter adapter = new MongoAdapter();

    @Test
    void connectsAndReportsVersion() {
        var config = new ConnectionConfig(DatabaseType.MONGODB, MONGO.getHost(), MONGO.getFirstMappedPort(),
                "app", null, null, false, null);

        var result = adapter.testConnection(config);

        assertThat(result.ok()).isTrue();
        assertThat(result.serverVersion()).startsWith("8");
        assertThat(result.capabilities()).contains(Capability.TEST_CONNECTION, Capability.DISCOVER_SCHEMA);
    }

    @Test
    void unreachableHostFails() {
        var config = new ConnectionConfig(DatabaseType.MONGODB, "127.0.0.1", 1, "app", null, null, false, null);

        var result = adapter.testConnection(config);

        assertThat(result.ok()).isFalse();
    }
}
