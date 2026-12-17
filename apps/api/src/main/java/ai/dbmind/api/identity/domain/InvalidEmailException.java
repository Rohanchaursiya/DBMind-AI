package ai.dbmind.api.identity.domain;

import ai.dbmind.api.shared.error.InvalidInputException;

public class InvalidEmailException extends InvalidInputException {

    public InvalidEmailException() {
        super("auth.invalid_email", "Enter a valid email address.");
    }
}
