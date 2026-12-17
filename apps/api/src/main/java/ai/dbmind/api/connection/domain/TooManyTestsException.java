package ai.dbmind.api.connection.domain;

import ai.dbmind.api.shared.error.RateLimitedException;

public class TooManyTestsException extends RateLimitedException {

    public TooManyTestsException() {
        super("connection.too_many_tests", "Too many connection tests are running. Try again in a moment.");
    }
}
