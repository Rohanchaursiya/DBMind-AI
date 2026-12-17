package ai.dbmind.api.shared.security;

import ai.dbmind.api.shared.error.UnauthenticatedException;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Who is making the current request. Modules inject this instead of touching Spring Security,
 * so they stay independent of how sessions are implemented.
 */
@Component
public class CurrentUser {

    /** The signed-in user's id. Throws when the request is anonymous. */
    public UUID id() {
        return findId().orElseThrow(() -> new UnauthenticatedException("auth.unauthenticated", "Sign in to continue."));
    }

    public Optional<UUID> findId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(authentication.getName()));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
