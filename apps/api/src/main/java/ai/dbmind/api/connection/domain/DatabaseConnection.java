package ai.dbmind.api.connection.domain;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Aggregate root: how to reach one customer database, inside one workspace. */
public final class DatabaseConnection {

    private final UUID id;
    private final UUID workspaceId;
    private final Instant createdAt;
    private ConnectionName name;
    private Environment environment;
    private Tags tags;
    private Endpoint endpoint;
    private SealedSecret secret;
    private ConnectionStatus status;
    private Instant lastCheckedAt;
    private String serverVersion;
    private List<String> capabilities;
    private String lastError;
    private Instant updatedAt;

    private DatabaseConnection(UUID id, UUID workspaceId, ConnectionName name, Environment environment, Tags tags,
            Endpoint endpoint, SealedSecret secret, TestState testState, Instant createdAt, Instant updatedAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.workspaceId = Objects.requireNonNull(workspaceId, "workspaceId");
        this.name = Objects.requireNonNull(name, "name");
        this.environment = Objects.requireNonNull(environment, "environment");
        this.tags = Objects.requireNonNull(tags, "tags");
        this.endpoint = Objects.requireNonNull(endpoint, "endpoint");
        this.secret = Objects.requireNonNull(secret, "secret");
        this.status = Objects.requireNonNull(testState.status(), "status");
        this.lastCheckedAt = testState.lastCheckedAt();
        this.serverVersion = testState.serverVersion();
        this.capabilities = List.copyOf(testState.capabilities());
        this.lastError = testState.lastError();
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public static DatabaseConnection create(UUID id, UUID workspaceId, ConnectionName name, Environment environment,
            Tags tags, Endpoint endpoint, SealedSecret secret, Instant now) {
        return new DatabaseConnection(id, workspaceId, name, environment, tags, endpoint, secret,
                TestState.UNTESTED, now, now);
    }

    public static DatabaseConnection restore(UUID id, UUID workspaceId, ConnectionName name, Environment environment,
            Tags tags, Endpoint endpoint, SealedSecret secret, TestState testState, Instant createdAt,
            Instant updatedAt) {
        return new DatabaseConnection(id, workspaceId, name, environment, tags, endpoint, secret, testState,
                createdAt, updatedAt);
    }

    /** Name, environment and tags: labels only, the connection itself is unchanged. */
    public void relabel(ConnectionName newName, Environment newEnvironment, Tags newTags, Instant now) {
        this.name = Objects.requireNonNull(newName, "newName");
        this.environment = Objects.requireNonNull(newEnvironment, "newEnvironment");
        this.tags = Objects.requireNonNull(newTags, "newTags");
        this.updatedAt = now;
    }

    /**
     * Points the connection somewhere else or changes its credentials. Whatever was learned about
     * the old target no longer applies, so the connection must be tested again.
     *
     * @return whether anything changed
     */
    public boolean reconfigure(Endpoint newEndpoint, SealedSecret newSecret, Instant now) {
        if (newEndpoint.kind() != endpoint.kind()) {
            throw new DatabaseTypeChangeException();
        }
        boolean changed = !newEndpoint.equals(endpoint) || !newSecret.equals(secret);
        if (changed) {
            this.endpoint = newEndpoint;
            this.secret = newSecret;
            applyTestState(TestState.UNTESTED);
            this.updatedAt = now;
        }
        return changed;
    }

    /**
     * Records a test. Success stores what the server is and allows; failure stores why, and drops
     * capabilities that can no longer be relied on.
     */
    public void recordTest(TestOutcome outcome) {
        applyTestState(outcome.ok()
                ? new TestState(ConnectionStatus.CONNECTED, outcome.checkedAt(), outcome.serverVersion(),
                        outcome.capabilities(), null)
                : new TestState(ConnectionStatus.FAILED, outcome.checkedAt(), serverVersion, List.of(),
                        outcome.error()));
    }

    private void applyTestState(TestState state) {
        this.status = state.status();
        this.lastCheckedAt = state.lastCheckedAt();
        this.serverVersion = state.serverVersion();
        this.capabilities = List.copyOf(state.capabilities());
        this.lastError = state.lastError();
    }

    public String serverVersion() {
        return serverVersion;
    }

    public List<String> capabilities() {
        return capabilities;
    }

    public String lastError() {
        return lastError;
    }

    public TestState testState() {
        return new TestState(status, lastCheckedAt, serverVersion, capabilities, lastError);
    }

    /** The connection's latest test, as stored. */
    public record TestState(ConnectionStatus status, Instant lastCheckedAt, String serverVersion,
            List<String> capabilities, String lastError) {

        public static final TestState UNTESTED = new TestState(ConnectionStatus.PENDING, null, null, List.of(), null);

        public TestState {
            capabilities = List.copyOf(capabilities);
        }
    }

    public UUID id() {
        return id;
    }

    public UUID workspaceId() {
        return workspaceId;
    }

    public ConnectionName name() {
        return name;
    }

    public Environment environment() {
        return environment;
    }

    public Tags tags() {
        return tags;
    }

    public Endpoint endpoint() {
        return endpoint;
    }

    public DatabaseKind kind() {
        return endpoint.kind();
    }

    public SealedSecret secret() {
        return secret;
    }

    public ConnectionStatus status() {
        return status;
    }

    public Instant lastCheckedAt() {
        return lastCheckedAt;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}
