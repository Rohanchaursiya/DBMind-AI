package ai.dbmind.api.identity.web;

import ai.dbmind.api.shared.security.SecurityCustomizer;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/**
 * Authenticates requests with the JWT access token, read from the session cookie (browsers) or the
 * Authorization header (API clients).
 */
@Component
class SessionSecurityCustomizer implements SecurityCustomizer {

    /** The session endpoints must work with an expired access token, so it is not read there. */
    private static final String SESSION_ENDPOINTS = "/api/v1/auth/";

    @Override
    public void customize(HttpSecurity http, AuthenticationEntryPoint problemEntryPoint) throws Exception {
        http.oauth2ResourceServer(resourceServer -> resourceServer
                .bearerTokenResolver(new CookieOrHeaderTokenResolver())
                .authenticationEntryPoint(problemEntryPoint)
                .jwt(jwt -> {}));
    }

    private static final class CookieOrHeaderTokenResolver implements BearerTokenResolver {

        private final DefaultBearerTokenResolver headerResolver = new DefaultBearerTokenResolver();

        @Override
        public String resolve(HttpServletRequest request) {
            if (request.getRequestURI().startsWith(SESSION_ENDPOINTS)) {
                return null;
            }
            String fromHeader = headerResolver.resolve(request);
            if (fromHeader != null) {
                return fromHeader;
            }
            Cookie[] cookies = request.getCookies();
            if (cookies == null) {
                return null;
            }
            return Arrays.stream(cookies)
                    .filter(cookie -> SessionCookieNames.ACCESS.equals(cookie.getName()))
                    .map(Cookie::getValue)
                    .filter(value -> !value.isBlank())
                    .findFirst()
                    .orElse(null);
        }
    }
}
