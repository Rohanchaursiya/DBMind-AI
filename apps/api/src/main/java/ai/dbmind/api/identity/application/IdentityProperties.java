package ai.dbmind.api.identity.application;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param webBaseUrl            where the web app runs; used to build links in emails
 * @param verificationTokenTtl  how long an email verification link stays valid
 * @param passwordResetTokenTtl how long a password reset link stays valid; short, as it grants account access
 * @param resendCooldown        minimum time between two emails of the same kind to the same account
 */
@ConfigurationProperties("dbmind.identity")
public record IdentityProperties(URI webBaseUrl, Duration verificationTokenTtl, Duration passwordResetTokenTtl,
        Duration resendCooldown) {}
