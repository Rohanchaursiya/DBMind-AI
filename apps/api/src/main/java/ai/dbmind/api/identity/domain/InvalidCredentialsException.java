package ai.dbmind.api.identity.domain;

import ai.dbmind.api.shared.error.UnauthenticatedException;

/** Same message whether the email or the password was wrong, so accounts cannot be discovered. */
public class InvalidCredentialsException extends UnauthenticatedException {

    public InvalidCredentialsException() {
        super("auth.invalid_credentials", "The email or password is incorrect.");
    }
}
