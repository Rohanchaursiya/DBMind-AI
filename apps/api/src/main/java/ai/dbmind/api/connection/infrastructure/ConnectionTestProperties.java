package ai.dbmind.api.connection.infrastructure;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param allowPrivateNetworks allow loopback and private (RFC 1918) addresses; only for development
 *                             and self-hosted setups, never on the shared cloud service
 * @param timeout              upper bound for one test, including DNS and the database's answer
 * @param maxConcurrentTests   tests allowed at the same time across the instance
 */
@ConfigurationProperties("dbmind.connections.test")
record ConnectionTestProperties(boolean allowPrivateNetworks, Duration timeout, int maxConcurrentTests) {}
