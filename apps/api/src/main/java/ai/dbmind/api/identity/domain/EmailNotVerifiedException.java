package ai.dbmind.api.identity.domain;

import ai.dbmind.api.shared.error.ForbiddenException;

/** Only raised after a correct password, so it reveals nothing to someone without the password. */
public class EmailNotVerifiedException extends ForbiddenException {

    public EmailNotVerifiedException() {
        super("auth.email_not_verified", "Confirm your email address before signing in.");
    }
}
