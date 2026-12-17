package ai.dbmind.api.workspace.api;

import java.util.UUID;

/**
 * The tenancy guard. Call it at the start of every use case that touches workspace data.
 *
 * <p>A user who is not a member gets "not found", never "forbidden", so workspace ids cannot be
 * probed. A member whose role is too weak gets "forbidden".
 */
public interface WorkspaceAccess {

    /** Checks that the signed-in user is a member with at least {@code minimum}; returns their role. */
    WorkspaceRole require(UUID workspaceId, WorkspaceRole minimum);
}
