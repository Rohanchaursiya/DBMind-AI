package ai.dbmind.api.workspace.api;

/** Roles in a workspace, strongest first. Each role may do everything the roles after it may. */
public enum WorkspaceRole {
    OWNER,
    ADMIN,
    MEMBER,
    VIEWER;

    /** Whether this role is at least as strong as {@code required}. */
    public boolean includes(WorkspaceRole required) {
        return ordinal() <= required.ordinal();
    }
}
