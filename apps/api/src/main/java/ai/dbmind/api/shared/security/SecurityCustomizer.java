package ai.dbmind.api.shared.security;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.AuthenticationEntryPoint;

/**
 * Lets a module add to the security filter chain (e.g. how requests are authenticated) without
 * the shared configuration knowing about it.
 */
@FunctionalInterface
public interface SecurityCustomizer {

    /**
     * @param problemEntryPoint renders authentication failures as problem details; use it for any
     *                          authentication mechanism the customizer adds
     */
    void customize(HttpSecurity http, AuthenticationEntryPoint problemEntryPoint) throws Exception;
}
