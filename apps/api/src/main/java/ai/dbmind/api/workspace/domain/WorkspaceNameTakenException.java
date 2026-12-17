package ai.dbmind.api.workspace.domain;

import ai.dbmind.api.shared.error.ConflictException;

public class WorkspaceNameTakenException extends ConflictException {

    public WorkspaceNameTakenException() {
        super("workspace.name_taken", "You already have a workspace with this name.");
    }
}
