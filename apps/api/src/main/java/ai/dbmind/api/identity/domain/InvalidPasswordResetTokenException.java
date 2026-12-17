package ai.dbmind.api.identity.domain;

import ai.dbmind.api.shared.error.InvalidInputException;

public class InvalidPasswordResetTokenException extends InvalidInputException {

    public InvalidPasswordResetTokenException() {
        super("auth.reset_token_invalid", "This password reset link is invalid or has expired.");
    }
}
