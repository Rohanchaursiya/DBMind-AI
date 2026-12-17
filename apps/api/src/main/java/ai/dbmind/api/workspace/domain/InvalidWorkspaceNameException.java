package ai.dbmind.api.workspace.domain;

import ai.dbmind.api.shared.error.InvalidInputException;

public class InvalidWorkspaceNameException extends InvalidInputException {

    public InvalidWorkspaceNameException(int maxLength) {
        super("workspace.invalid_name", "Enter a name of at most %d characters.".formatted(maxLength));
    }
}
