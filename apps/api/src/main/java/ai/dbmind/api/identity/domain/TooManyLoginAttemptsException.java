package ai.dbmind.api.identity.domain;

import ai.dbmind.api.shared.error.RateLimitedException;

public class TooManyLoginAttemptsException extends RateLimitedException {

    public TooManyLoginAttemptsException() {
        super("auth.too_many_attempts", "Too many sign-in attempts. Wait a few minutes and try again.");
    }
}
