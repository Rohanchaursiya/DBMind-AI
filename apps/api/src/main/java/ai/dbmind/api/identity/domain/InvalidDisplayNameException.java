package ai.dbmind.api.identity.domain;

import ai.dbmind.api.shared.error.InvalidInputException;

public class InvalidDisplayNameException extends InvalidInputException {

    public InvalidDisplayNameException(int maxLength) {
        super("auth.invalid_display_name", "Enter a name of at most %d characters.".formatted(maxLength));
    }
}
