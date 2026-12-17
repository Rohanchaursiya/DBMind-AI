package ai.dbmind.api.identity.application;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param webBaseUrl           where the web app runs; used to build links in emails
 * @param verificationTokenTtl how long a verification link stays valid
 * @param resendCooldown       minimum time between two verification emails to the same account
 */
@ConfigurationProperties("dbmind.identity")
public record IdentityProperties(URI webBaseUrl, Duration verificationTokenTtl, Duration resendCooldown) {}
