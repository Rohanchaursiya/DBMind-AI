package ai.dbmind.api.connection.infrastructure;

import ai.dbmind.adapter.spi.AdapterRegistry;
import ai.dbmind.adapter.spi.ConnectionConfig;
import ai.dbmind.adapter.spi.ConnectionTestResult;
import ai.dbmind.adapter.spi.DatabaseType;
import ai.dbmind.api.connection.application.ConnectionTester;
import ai.dbmind.api.connection.domain.ConnectionSecret;
import ai.dbmind.api.connection.domain.Endpoint;
import ai.dbmind.api.connection.domain.HostNotAllowedException;
import ai.dbmind.api.connection.domain.TestOutcome;
import ai.dbmind.api.connection.domain.TooManyTestsException;
import java.net.UnknownHostException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.stereotype.Component;

/**
 * Runs a test through the database adapter (libs/adapter-*), with three safeguards: the host
 * policy, a bound on concurrent tests (a bulkhead, so slow databases cannot exhaust the API), and
 * an overall time limit.
 */
@Component
class AdapterConnectionTester implements ConnectionTester, DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(AdapterConnectionTester.class);
    private static final String REDACTED = "****";

    private final AdapterRegistry adapters;
    private final ConnectionHostGuard hostGuard;
    private final ConnectionTestProperties properties;
    private final Clock clock;
    private final Semaphore slots;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    AdapterConnectionTester(AdapterRegistry adapters, ConnectionHostGuard hostGuard, ConnectionTestProperties properties,
            Clock clock) {
        this.adapters = adapters;
        this.hostGuard = hostGuard;
        this.properties = properties;
        this.clock = clock;
        this.slots = new Semaphore(properties.maxConcurrentTests());
    }

    @Override
    public TestOutcome test(Endpoint endpoint, ConnectionSecret secret) {
        if (!slots.tryAcquire()) {
            throw new TooManyTestsException();
        }
        Instant started = clock.instant();
        try {
            hostGuard.check(endpoint, secret);
            Future<ConnectionTestResult> result = executor.submit(() -> adapters
                    .get(DatabaseType.valueOf(endpoint.kind().name()))
                    .testConnection(configFor(endpoint, secret)));
            return toOutcome(result.get(properties.timeout().toMillis(), java.util.concurrent.TimeUnit.MILLISECONDS),
                    secret, started);
        } catch (HostNotAllowedException e) {
            throw e;
        } catch (UnknownHostException e) {
            return failed("Unknown host: " + e.getMessage(), secret, started);
        } catch (TimeoutException e) {
            return failed("No answer within %d seconds.".formatted(properties.timeout().toSeconds()), secret, started);
        } catch (ExecutionException e) {
            log.warn("Connection test failed unexpectedly", e.getCause());
            return failed("The test could not be completed: " + e.getCause().getClass().getSimpleName(), secret,
                    started);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return failed("The test was interrupted.", secret, started);
        } finally {
            slots.release();
        }
    }

    private TestOutcome toOutcome(ConnectionTestResult result, ConnectionSecret secret, Instant started) {
        if (!result.ok()) {
            return failed(result.error(), secret, started);
        }
        List<String> capabilities = result.capabilities().stream().map(Enum::name).sorted().toList();
        return new TestOutcome(true, result.serverVersion(), capabilities, result.warnings(), null,
                elapsed(started), clock.instant());
    }

    private TestOutcome failed(String error, ConnectionSecret secret, Instant started) {
        return TestOutcome.failed(scrub(error, secret), elapsed(started), clock.instant());
    }

    /** Driver messages should never contain the secret; make sure of it. */
    private static String scrub(String message, ConnectionSecret secret) {
        if (message == null) {
            return "The connection failed.";
        }
        String scrubbed = message.replace(secret.value(), REDACTED);
        if (secret instanceof ConnectionSecret.ConnectionString) {
            scrubbed = scrubbed.replaceAll("(mongodb(?:\\+srv)?://[^:@/\\s]*):[^@/\\s]*@", "$1:" + REDACTED + "@");
        }
        return scrubbed.length() > 500 ? scrubbed.substring(0, 500) + "…" : scrubbed;
    }

    private Duration elapsed(Instant started) {
        return Duration.between(started, clock.instant());
    }

    private static ConnectionConfig configFor(Endpoint endpoint, ConnectionSecret secret) {
        return switch (endpoint) {
            case Endpoint.Postgres postgres -> new ConnectionConfig(DatabaseType.POSTGRESQL, postgres.host(),
                    postgres.port(), postgres.databaseName(), postgres.username(), secret.value().toCharArray(),
                    postgres.tls(), null);
            case Endpoint.Mongo mongo -> new ConnectionConfig(DatabaseType.MONGODB, null, 0, mongo.databaseName(),
                    null, null, mongo.tls(), secret.value());
        };
    }

    @Override
    public void destroy() {
        executor.shutdownNow();
    }
}
