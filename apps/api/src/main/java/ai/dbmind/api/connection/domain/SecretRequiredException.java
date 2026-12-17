package ai.dbmind.api.connection.domain;

import ai.dbmind.api.shared.error.InvalidInputException;

public class SecretRequiredException extends InvalidInputException {

    public SecretRequiredException() {
        super("connection.secret_required", "Enter the password or connection string.");
    }
}
