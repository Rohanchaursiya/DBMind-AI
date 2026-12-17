package ai.dbmind.api.connection.domain;

import ai.dbmind.api.shared.error.ConflictException;

public class ConnectionNameTakenException extends ConflictException {

    public ConnectionNameTakenException() {
        super("connection.name_taken", "This workspace already has a connection with this name.");
    }
}
