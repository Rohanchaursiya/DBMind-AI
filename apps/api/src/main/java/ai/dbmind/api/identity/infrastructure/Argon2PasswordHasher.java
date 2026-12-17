package ai.dbmind.api.identity.infrastructure;

import ai.dbmind.api.identity.application.PasswordHasher;
import java.util.Map;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Argon2id (OWASP's first choice). Hashes are prefixed with the algorithm id ({@code {argon2}...}),
 * so the algorithm or its parameters can be upgraded later without invalidating existing passwords.
 */
@Component
class Argon2PasswordHasher implements PasswordHasher {

    private static final String ARGON2 = "argon2";

    private final PasswordEncoder encoder = new DelegatingPasswordEncoder(ARGON2,
            Map.of(ARGON2, Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8()));

    @Override
    public String hash(String rawPassword) {
        return encoder.encode(rawPassword);
    }

    @Override
    public boolean matches(String rawPassword, String hash) {
        return rawPassword != null && hash != null && encoder.matches(rawPassword, hash);
    }
}
