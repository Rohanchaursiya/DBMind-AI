package ai.dbmind.api.connection.api;

import java.util.UUID;

/** Facts other modules react to (discovery starts when a connection is created or reconfigured). */
public final class ConnectionEvents {

    private ConnectionEvents() {}

    public record ConnectionCreated(UUID workspaceId, UUID connectionId) {}

    public record ConnectionReconfigured(UUID workspaceId, UUID connectionId) {}

    public record ConnectionDeleted(UUID workspaceId, UUID connectionId) {}
}
