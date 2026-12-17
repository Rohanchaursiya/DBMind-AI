package ai.dbmind.api.identity.domain;

import ai.dbmind.api.shared.error.InvalidInputException;

public class WeakPasswordException extends InvalidInputException {

    public WeakPasswordException(String message) {
        super("auth.weak_password", message);
    }
}
