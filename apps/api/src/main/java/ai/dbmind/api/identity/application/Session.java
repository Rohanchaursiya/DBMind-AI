package ai.dbmind.api.identity.application;

import java.time.Instant;

/** The secrets handed to the browser for one session. Never logged. */
public record Session(String accessToken, Instant accessExpiresAt, String refreshToken, Instant refreshExpiresAt) {

    @Override
    public String toString() {
        return "Session[accessExpiresAt=%s, refreshExpiresAt=%s]".formatted(accessExpiresAt, refreshExpiresAt);
    }
}
