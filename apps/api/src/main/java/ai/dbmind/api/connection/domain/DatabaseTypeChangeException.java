package ai.dbmind.api.connection.domain;

import ai.dbmind.api.shared.error.InvalidInputException;

public class DatabaseTypeChangeException extends InvalidInputException {

    public DatabaseTypeChangeException() {
        super("connection.type_immutable", "The database type of a connection cannot change. Create a new connection instead.");
    }
}
