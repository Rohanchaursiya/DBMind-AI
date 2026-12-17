package ai.dbmind.api.shared.security;

import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Deny-by-default baseline. Endpoints are public only when a module declares them through
 * {@link PublicEndpoints}. Cookie-based sessions and CSRF protection are added with login
 * (feat/auth-session); until then no request can authenticate, so CSRF has nothing to protect.
 */
@Configuration(proxyBeanMethods = false)
class SecurityConfig {

    private static final String[] PLATFORM_PUBLIC_GET = {"/actuator/health", "/actuator/health/**", "/actuator/info"};

    @Bean
    SecurityFilterChain apiSecurityFilterChain(HttpSecurity http, List<PublicEndpoints> publicEndpoints,
            ProblemDetailsSecurityHandler problemHandler) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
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
                        .accessDeniedHandler(problemHandler))
                .build();
    }
}
