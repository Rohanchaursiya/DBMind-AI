package ai.dbmind.api.connection.api;

import java.util.UUID;

/** Lets other modules check that a connection belongs to a workspace, without seeing its details. */
public interface ConnectionDirectory {

    boolean exists(UUID workspaceId, UUID connectionId);
}
