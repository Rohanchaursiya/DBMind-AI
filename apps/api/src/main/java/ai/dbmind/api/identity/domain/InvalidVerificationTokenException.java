package ai.dbmind.api.identity.domain;

import ai.dbmind.api.shared.error.InvalidInputException;

public class InvalidVerificationTokenException extends InvalidInputException {

    public InvalidVerificationTokenException() {
        super("auth.verification_token_invalid", "This verification link is invalid or has expired.");
    }
}
