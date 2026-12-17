package ai.dbmind.api.connection.domain;

import ai.dbmind.api.shared.error.InvalidInputException;

public record ConnectionName(String value) {

    public static final int MAX_LENGTH = 100;

    public ConnectionName {
        value = value == null ? "" : value.strip();
        if (value.isEmpty() || value.length() > MAX_LENGTH) {
            throw new InvalidInputException("connection.invalid_name",
                    "Enter a name of at most %d characters.".formatted(MAX_LENGTH));
        }
    }

    public static ConnectionName of(String raw) {
        return new ConnectionName(raw);
    }
}
