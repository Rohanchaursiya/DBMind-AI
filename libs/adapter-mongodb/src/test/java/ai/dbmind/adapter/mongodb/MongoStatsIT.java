package ai.dbmind.adapter.mongodb;

import static org.assertj.core.api.Assertions.assertThat;

import ai.dbmind.adapter.spi.ConnectionConfig;
import ai.dbmind.adapter.spi.DatabaseType;
import ai.dbmind.adapter.spi.stats.DatabaseStats;
import ai.dbmind.adapter.spi.stats.MetricKey;
import ai.dbmind.adapter.spi.stats.MetricStatus;
import com.mongodb.client.MongoClients;
import java.util.List;
import java.util.stream.IntStream;
import org.bson.Document;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
class MongoStatsIT {

    /** With authentication, so that a read-only account is really limited. */
    @Container
    static final GenericContainer<?> MONGO = new GenericContainer<>("mongo:8")
            .withEnv("MONGO_INITDB_ROOT_USERNAME", "root")
            .withEnv("MONGO_INITDB_ROOT_PASSWORD", "root")
            .withExposedPorts(27017)
            .waitingFor(Wait.forLogMessage("(?i).*waiting for connections.*", 2));

    @BeforeAll
    static void seed() {
        try (var client = MongoClients.create(uri("root", "root"))) {
            var shop = client.getDatabase("shop");
            shop.getCollection("users").insertMany(
                    IntStream.range(0, 120).mapToObj(i -> new Document("email", "u" + i + "@example.com")).toList());
            shop.getCollection("users").createIndex(new Document("email", 1));
            shop.getCollection("orders").insertOne(new Document("total", 10));
            var admin = client.getDatabase("admin");
            admin.runCommand(new Document("createUser", "reader").append("pwd", "reader")
                    .append("roles", List.of(new Document("role", "read").append("db", "shop"))));
            admin.runCommand(new Document("createUser", "monitor").append("pwd", "monitor")
                    .append("roles", List.of(new Document("role", "read").append("db", "shop"),
                            new Document("role", "clusterMonitor").append("db", "admin"))));
        }
    }

    @Test
    void aMonitoringAccountGetsEveryMetric() {
        DatabaseStats stats = collect("monitor");

        assertThat(stats.metrics()).allSatisfy(metric -> assertThat(metric.status()).isEqualTo(MetricStatus.AVAILABLE));
        assertThat(stats.get(MetricKey.ESTIMATED_ROWS).value()).isEqualTo(121);
        assertThat(stats.get(MetricKey.INDEX_COUNT).value()).isEqualTo(3); // _id on both collections, email
        assertThat(stats.get(MetricKey.DATABASE_SIZE).value())
                .isGreaterThanOrEqualTo(stats.get(MetricKey.INDEX_SIZE).value());
        assertThat(stats.get(MetricKey.CONNECTIONS).value()).isGreaterThanOrEqualTo(1);
        assertThat(stats.get(MetricKey.CACHE_HIT_RATIO).value()).isBetween(0.0, 1.0);
    }

    @Test
    void withoutClusterMonitorServerMetricsSayWhatToGrant() {
        DatabaseStats stats = collect("reader");

        assertThat(stats.get(MetricKey.ESTIMATED_ROWS).value()).isEqualTo(121);
        assertThat(List.of(MetricKey.CONNECTIONS, MetricKey.UPTIME, MetricKey.CACHE_HIT_RATIO))
                .allSatisfy(key -> {
                    assertThat(stats.get(key).status()).isEqualTo(MetricStatus.UNAVAILABLE);
                    assertThat(stats.get(key).reason()).isEqualTo(MongoStatsReader.GRANT_CLUSTER_MONITOR);
                });
    }

    @Test
    void cacheHitRatioIsNotSupportedWithoutWiredTiger() {
        var metrics = MongoStatsReader.serverStatus(new Document("uptime", 5)
                .append("connections", new Document("current", 2)));

        assertThat(metrics).filteredOn(m -> m.key() == MetricKey.CACHE_HIT_RATIO).singleElement()
                .satisfies(m -> assertThat(m.status()).isEqualTo(MetricStatus.NOT_SUPPORTED));
    }

    private static DatabaseStats collect(String user) {
        return new MongoAdapter().collectStats(
                new ConnectionConfig(DatabaseType.MONGODB, null, 0, "shop", null, null, false, uri(user, user)));
    }

    private static String uri(String user, String password) {
        return "mongodb://%s:%s@%s:%d/?authSource=admin".formatted(user, password, MONGO.getHost(),
                MONGO.getMappedPort(27017));
    }
}
