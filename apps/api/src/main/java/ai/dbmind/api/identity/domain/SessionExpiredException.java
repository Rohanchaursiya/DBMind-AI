package ai.dbmind.api.identity.domain;

import ai.dbmind.api.shared.error.UnauthenticatedException;

public class SessionExpiredException extends UnauthenticatedException {

    public SessionExpiredException() {
        super("auth.session_expired", "Your session has ended. Please sign in again.");
    }
}
