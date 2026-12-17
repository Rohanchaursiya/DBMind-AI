package ai.dbmind.api.workspace.application;

import ai.dbmind.api.workspace.api.WorkspaceRole;
import ai.dbmind.api.workspace.domain.Workspace;
import java.time.Instant;
import java.util.UUID;

/** A workspace as seen by one user: with their role. */
public record WorkspaceView(UUID id, String name, WorkspaceRole role, Instant createdAt) {

    static WorkspaceView of(Workspace workspace, WorkspaceRole role) {
        return new WorkspaceView(workspace.id(), workspace.name().value(), role, workspace.createdAt());
    }
}
