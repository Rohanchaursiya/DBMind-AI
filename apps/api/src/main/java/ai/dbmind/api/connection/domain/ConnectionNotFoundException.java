package ai.dbmind.api.connection.domain;

import ai.dbmind.api.shared.error.NotFoundException;

public class ConnectionNotFoundException extends NotFoundException {

    public ConnectionNotFoundException() {
        super("connection.not_found", "This connection does not exist.");
    }
}
