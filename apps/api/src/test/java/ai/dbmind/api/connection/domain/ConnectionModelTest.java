package ai.dbmind.api.connection.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.dbmind.api.shared.error.InvalidInputException;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ConnectionModelTest {

    @Test
    void mongoStringRevealsWhereItPointsButNotThePassword() {
        var parsed = MongoConnectionString.parse("mongodb+srv://app%40reader:s3cret@cluster0.abc.mongodb.net/?retryWrites=true");

        assertThat(parsed.hosts()).isEqualTo("cluster0.abc.mongodb.net");
        assertThat(parsed.username()).isEqualTo("app@reader");
        assertThat(parsed.tls()).as("SRV implies TLS").isTrue();
        assertThat(parsed.toString()).doesNotContain("s3cret");
        assertThat(parsed.endpoint("shop").toString()).doesNotContain("s3cret");
    }

    @Test
    void mongoStringWithSeveralHostsAndOptions() {
        var parsed = MongoConnectionString.parse("mongodb://h1:27017,h2:27018/admin?replicaSet=rs0&tls=true");

        assertThat(parsed.hosts()).isEqualTo("h1:27017,h2:27018");
        assertThat(parsed.username()).isNull();
        assertThat(parsed.tls()).isTrue();
        assertThat(MongoConnectionString.parse("mongodb+srv://u:p@c.example.net/?tls=false").tls()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "postgres://u:p@h/db", "mongodb://", "mongodb:/missing-slash", "not a uri"})
    void rejectsStringsThatAreNotMongoUris(String raw) {
        assertThatThrownBy(() -> MongoConnectionString.parse(raw))
                .isInstanceOf(InvalidInputException.class)
                .extracting("code").isEqualTo("connection.invalid_connection_string");
    }

    @Test
    void tagsAreTrimmedDeduplicatedAndLimited() {
        assertThat(Tags.of(List.of(" core ", "core", "eu")).values()).containsExactly("core", "eu");
        assertThatThrownBy(() -> Tags.of(Collections.nCopies(11, "x").stream().map(t -> t + Math.random()).toList()))
                .isInstanceOf(InvalidInputException.class);
        assertThatThrownBy(() -> Tags.of(List.of("x".repeat(31)))).isInstanceOf(InvalidInputException.class);
    }

    @Test
    void reconfiguringMakesTheConnectionPendingAgain() {
        var connection = postgres();
        var restored = DatabaseConnection.restore(connection.id(), connection.workspaceId(), connection.name(),
                connection.environment(), connection.tags(), connection.endpoint(), connection.secret(),
                new DatabaseConnection.TestState(ConnectionStatus.CONNECTED, Instant.EPOCH, "17.2",
                        List.of("DISCOVER_SCHEMA"), null),
                connection.createdAt(), connection.updatedAt());

        boolean unchanged = restored.reconfigure(restored.endpoint(), restored.secret(), Instant.EPOCH);
        assertThat(unchanged).isFalse();
        assertThat(restored.status()).isEqualTo(ConnectionStatus.CONNECTED);

        boolean changed = restored.reconfigure(new Endpoint.Postgres("db2", 5432, "shop", "reader", true),
                restored.secret(), Instant.EPOCH);
        assertThat(changed).isTrue();
        assertThat(restored.status()).isEqualTo(ConnectionStatus.PENDING);
        assertThat(restored.lastCheckedAt()).isNull();
        assertThat(restored.serverVersion()).isNull();
        assertThat(restored.capabilities()).isEmpty();
    }

    @Test
    void recordsSuccessfulAndFailedTests() {
        var connection = postgres();
        Instant at = Instant.parse("2026-12-17T10:00:00Z");

        connection.recordTest(new TestOutcome(true, "17.2", List.of("DISCOVER_SCHEMA"), List.of(), null,
                java.time.Duration.ofMillis(40), at));
        assertThat(connection.status()).isEqualTo(ConnectionStatus.CONNECTED);
        assertThat(connection.serverVersion()).isEqualTo("17.2");
        assertThat(connection.capabilities()).containsExactly("DISCOVER_SCHEMA");

        connection.recordTest(TestOutcome.failed("password authentication failed", java.time.Duration.ZERO, at));
        assertThat(connection.status()).isEqualTo(ConnectionStatus.FAILED);
        assertThat(connection.lastError()).isEqualTo("password authentication failed");
        assertThat(connection.capabilities()).as("stale capabilities are dropped").isEmpty();
    }

    @Test
    void sameServerComparesHostAndPortOnly() {
        var a = new Endpoint.Postgres("DB.internal", 5432, "shop", "reader", true);

        assertThat(a.sameServerAs(new Endpoint.Postgres("db.internal", 5432, "other", "admin", false))).isTrue();
        assertThat(a.sameServerAs(new Endpoint.Postgres("evil.example", 5432, "shop", "reader", true))).isFalse();
        assertThat(a.sameServerAs(new Endpoint.Postgres("db.internal", 6543, "shop", "reader", true))).isFalse();
    }

    @Test
    void theDatabaseTypeCannotChange() {
        var connection = postgres();

        assertThatThrownBy(() -> connection.reconfigure(new Endpoint.Mongo("h", null, "shop", false),
                connection.secret(), Instant.EPOCH)).isInstanceOf(DatabaseTypeChangeException.class);
    }

    private static DatabaseConnection postgres() {
        return DatabaseConnection.create(UUID.randomUUID(), UUID.randomUUID(), ConnectionName.of("Prod"),
                Environment.PRODUCTION, Tags.of(List.of()), new Endpoint.Postgres("db", 5432, "shop", "reader", true),
                new SealedSecret(new byte[] {1, 2, 3}), Instant.EPOCH);
    }
}
