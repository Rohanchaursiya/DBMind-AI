package ai.dbmind.api.identity.application;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * @param jwtSecret                 HMAC key for access tokens; at least 32 bytes (256 bits)
 * @param accessTokenTtl            lifetime of an access token; short, because it cannot be revoked
 * @param refreshTokenTtl           how long a session survives without activity
 * @param cookieSecure              send cookies over HTTPS only; disable only for local HTTP
 * @param maxFailedAttemptsPerAccount failed sign-ins allowed per account within the window
 * @param maxFailedAttemptsPerClient  failed sign-ins allowed per client address within the window
 * @param attemptWindow             window over which failed attempts are counted
 */
@Validated
@ConfigurationProperties("dbmind.auth")
public record SessionProperties(
        @NotNull @Size(min = 32) String jwtSecret,
        @NotNull Duration accessTokenTtl,
        @NotNull Duration refreshTokenTtl,
        boolean cookieSecure,
        @Min(1) int maxFailedAttemptsPerAccount,
        @Min(1) int maxFailedAttemptsPerClient,
        @NotNull Duration attemptWindow) {

    @Override
    public String toString() {
        return "SessionProperties[accessTokenTtl=%s, refreshTokenTtl=%s, cookieSecure=%s]"
                .formatted(accessTokenTtl, refreshTokenTtl, cookieSecure);
    }
}
