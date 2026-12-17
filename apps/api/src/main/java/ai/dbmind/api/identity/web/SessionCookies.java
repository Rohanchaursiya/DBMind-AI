package ai.dbmind.api.identity.web;

import ai.dbmind.api.identity.application.Session;
import ai.dbmind.api.identity.application.SessionProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * Builds the session cookies. Both are HttpOnly, so page scripts (and any injected script) cannot
 * read them. The refresh cookie is scoped to the session endpoints and is SameSite=Strict, so it is
 * sent nowhere else.
 */
@Component
class SessionCookies {

    private static final String ACCESS_PATH = "/api";
    private static final String REFRESH_PATH = "/api/v1/auth";

    private final SessionProperties properties;
    private final Clock clock;

    SessionCookies(SessionProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    HttpHeaders set(Session session) {
        Instant now = clock.instant();
        return headers(
                cookie(SessionCookieNames.ACCESS, session.accessToken(), ACCESS_PATH, "Lax",
                        Duration.between(now, session.accessExpiresAt())),
                cookie(SessionCookieNames.REFRESH, session.refreshToken(), REFRESH_PATH, "Strict",
                        Duration.between(now, session.refreshExpiresAt())));
    }

    HttpHeaders clear() {
        return headers(
                cookie(SessionCookieNames.ACCESS, "", ACCESS_PATH, "Lax", Duration.ZERO),
                cookie(SessionCookieNames.REFRESH, "", REFRESH_PATH, "Strict", Duration.ZERO));
    }

    private ResponseCookie cookie(String name, String value, String path, String sameSite, Duration maxAge) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(properties.cookieSecure())
                .sameSite(sameSite)
                .path(path)
                .maxAge(maxAge)
                .build();
    }

    private static HttpHeaders headers(ResponseCookie... cookies) {
        var headers = new HttpHeaders();
        for (ResponseCookie cookie : cookies) {
            headers.add(HttpHeaders.SET_COOKIE, cookie.toString());
        }
        return headers;
    }
}
