package ai.dbmind.api.workspace.domain;

import ai.dbmind.api.shared.error.ForbiddenException;
import ai.dbmind.api.workspace.api.WorkspaceRole;

public class InsufficientWorkspaceRoleException extends ForbiddenException {

    public InsufficientWorkspaceRoleException(WorkspaceRole required) {
        super("workspace.forbidden", "This needs the %s role or higher in this workspace."
                .formatted(required.name().toLowerCase(java.util.Locale.ROOT)));
    }
}
