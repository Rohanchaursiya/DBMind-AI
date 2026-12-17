package ai.dbmind.api.connection.domain;

import ai.dbmind.api.shared.error.InvalidInputException;

/** A saved secret is only sent to the server it was saved for. */
public class SecretReentryRequiredException extends InvalidInputException {

    public SecretReentryRequiredException() {
        super("connection.secret_reentry_required",
                "Enter the password again: a saved password is only sent to the server it was saved for.");
    }
}
