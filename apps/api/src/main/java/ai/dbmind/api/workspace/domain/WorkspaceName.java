package ai.dbmind.api.workspace.domain;

/** A workspace's display name: trimmed, 1 to 80 characters. */
public record WorkspaceName(String value) {

    public static final int MAX_LENGTH = 80;

    public WorkspaceName {
        value = value == null ? "" : value.strip();
        if (value.isEmpty() || value.length() > MAX_LENGTH) {
            throw new InvalidWorkspaceNameException(MAX_LENGTH);
        }
    }

    public static WorkspaceName of(String raw) {
        return new WorkspaceName(raw);
    }

    @Override
    public String toString() {
        return value;
    }
}
