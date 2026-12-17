package ai.dbmind.api.connection.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.dbmind.adapter.spi.AdapterRegistry;
import ai.dbmind.adapter.spi.Capability;
import ai.dbmind.adapter.spi.ConnectionConfig;
import ai.dbmind.adapter.spi.ConnectionTestResult;
import ai.dbmind.adapter.spi.DatabaseAdapter;
import ai.dbmind.adapter.spi.DatabaseType;
import ai.dbmind.api.connection.domain.ConnectionSecret;
import ai.dbmind.api.connection.domain.Endpoint;
import ai.dbmind.api.connection.domain.TooManyTestsException;
import java.net.InetAddress;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class AdapterConnectionTesterTest {

    private static final Endpoint POSTGRES = new Endpoint.Postgres("10.0.0.5", 5432, "shop", "reader", false);
    private static final ConnectionSecret SECRET = new ConnectionSecret.Password("hunter2-secret");

    @Test
    void mapsASuccessfulResult() {
        var tester = tester(config -> new ConnectionTestResult(true, "17.2",
                Set.of(Capability.DISCOVER_SCHEMA, Capability.TEST_CONNECTION), List.of("grant pg_monitor"), null),
                Duration.ofSeconds(5), 2);

        var outcome = tester.test(POSTGRES, SECRET);

        assertThat(outcome.ok()).isTrue();
        assertThat(outcome.serverVersion()).isEqualTo("17.2");
        assertThat(outcome.capabilities()).containsExactly("DISCOVER_SCHEMA", "TEST_CONNECTION");
        assertThat(outcome.warnings()).containsExactly("grant pg_monitor");
    }

    @Test
    void removesTheSecretFromErrorMessages() {
        var tester = tester(config -> ConnectionTestResult.failed("auth failed for password hunter2-secret"),
                Duration.ofSeconds(5), 2);

        var outcome = tester.test(POSTGRES, SECRET);

        assertThat(outcome.ok()).isFalse();
        assertThat(outcome.error()).doesNotContain("hunter2-secret").contains("****");
    }

    @Test
    void removesPasswordsFromConnectionStringsInErrors() {
        var tester = tester(config -> ConnectionTestResult.failed(
                "cannot reach mongodb://reader:other-pw@10.0.0.5:27017"), Duration.ofSeconds(5), 2);

        var outcome = tester.test(new Endpoint.Mongo("10.0.0.5:27017", "reader", "x", false),
                new ConnectionSecret.ConnectionString("mongodb://reader:pw@10.0.0.5:27017/x"));

        assertThat(outcome.error()).doesNotContain("other-pw").contains("mongodb://reader:****@");
    }

    @Test
    void givesUpAfterTheTimeout() {
        var tester = tester(config -> {
            sleep(Duration.ofSeconds(5));
            return null;
        }, Duration.ofMillis(200), 2);

        var outcome = tester.test(POSTGRES, SECRET);

        assertThat(outcome.ok()).isFalse();
        assertThat(outcome.error()).startsWith("No answer within");
    }

    @Test
    void refusesNewTestsWhenAllSlotsAreBusy() throws Exception {
        var started = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var tester = tester(config -> {
            started.countDown();
            await(release);
            return ConnectionTestResult.failed("x");
        }, Duration.ofSeconds(5), 1);
        try (var background = Executors.newVirtualThreadPerTaskExecutor()) {
            background.submit(() -> tester.test(POSTGRES, SECRET));
            started.await();

            assertThatThrownBy(() -> tester.test(POSTGRES, SECRET)).isInstanceOf(TooManyTestsException.class);
            release.countDown();
        }
    }

    private static AdapterConnectionTester tester(Function<ConnectionConfig, ConnectionTestResult> behaviour,
            Duration timeout, int slots) {
        DatabaseAdapter fake = new DatabaseAdapter() {
            @Override
            public DatabaseType type() {
                return DatabaseType.POSTGRESQL;
            }

            @Override
            public ConnectionTestResult testConnection(ConnectionConfig config) {
                return behaviour.apply(config);
            }
        };
        DatabaseAdapter fakeMongo = new DatabaseAdapter() {
            @Override
            public DatabaseType type() {
                return DatabaseType.MONGODB;
            }

            @Override
            public ConnectionTestResult testConnection(ConnectionConfig config) {
                return behaviour.apply(config);
            }
        };
        var properties = new ConnectionTestProperties(true, timeout, slots);
        ai.dbmind.core.net.HostResolver literalOnly = new ai.dbmind.core.net.HostResolver() {
            @Override
            public List<InetAddress> addresses(String host) throws java.net.UnknownHostException {
                return List.of(InetAddress.getByName(host));
            }

            @Override
            public List<String> mongoSrvTargets(String host) {
                return List.of();
            }
        };
        return new AdapterConnectionTester(new AdapterRegistry(List.of(fake, fakeMongo)),
                new ConnectionHostGuard(new ai.dbmind.core.net.HostPolicy(literalOnly, true)), properties,
                Clock.systemUTC());
    }

    private static void sleep(Duration duration) {
        try {
            Thread.sleep(duration);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
