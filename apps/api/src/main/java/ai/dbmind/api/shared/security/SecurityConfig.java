package ai.dbmind.api.shared.security;

import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.session.NullAuthenticatedSessionStrategy;
import org.springframework.security.web.csrf.CsrfFilter;

/**
 * Deny-by-default baseline.
 *
 * <ul>
 *   <li>Endpoints are public only when a module declares them through {@link PublicEndpoints}.
 *   <li>How requests authenticate is contributed by modules through {@link SecurityCustomizer}.
 *   <li>CSRF uses the double-submit cookie pattern for single-page apps: the browser receives an
 *       {@code XSRF-TOKEN} cookie and must echo it in an {@code X-XSRF-TOKEN} header on every
 *       state-changing request. Needed because sessions travel in cookies.
 * </ul>
 */
@Configuration(proxyBeanMethods = false)
class SecurityConfig {

    private static final String[] PLATFORM_PUBLIC_GET = {"/actuator/health", "/actuator/health/**", "/actuator/info"};

    @Bean
    SecurityFilterChain apiSecurityFilterChain(HttpSecurity http, List<PublicEndpoints> publicEndpoints,
            List<SecurityCustomizer> customizers, ProblemDetailsSecurityHandler problemHandler) throws Exception {
        http
                // Every request authenticates from the access cookie. Spring's default would reset the
                // CSRF token on each of those "authentications", so the token churned all session and
                // writes racing other requests were rejected. Stateless double-submit needs no reset.
                .csrf(csrf -> csrf.spa().sessionAuthenticationStrategy(new NullAuthenticatedSessionStrategy()))
                .addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers(HttpMethod.GET, PLATFORM_PUBLIC_GET).permitAll();
                    auth.requestMatchers("/error").permitAll();
                    publicEndpoints.stream()
                            .flatMap(contributor -> contributor.endpoints().stream())
                            .forEach(endpoint -> auth.requestMatchers(endpoint.method(), endpoint.pattern()).permitAll());
                    auth.anyRequest().authenticated();
                })
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(problemHandler)
                        .accessDeniedHandler(problemHandler));
        for (SecurityCustomizer customizer : customizers) {
            customizer.customize(http, problemHandler);
        }
        return http.build();
    }
}
