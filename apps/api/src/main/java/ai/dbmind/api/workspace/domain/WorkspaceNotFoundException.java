package ai.dbmind.api.workspace.domain;

import ai.dbmind.api.shared.error.NotFoundException;

/** Also used when the workspace exists but the caller is not a member. */
public class WorkspaceNotFoundException extends NotFoundException {

    public WorkspaceNotFoundException() {
        super("workspace.not_found", "This workspace does not exist or you do not have access to it.");
    }
}
