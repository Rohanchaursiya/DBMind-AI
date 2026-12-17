package ai.dbmind.collector.config;

import java.nio.file.Path;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param pollInterval          how often to look for queued runs
 * @param staleRunTimeout       a RUNNING run older than this belonged to a collector that died
 * @param allowPrivateNetworks  same meaning as in the API: development and self-hosting only
 * @param credentialsKeysetPath the keyset the API encrypts connection secrets with (read only here)
 */
@ConfigurationProperties("dbmind.collector")
public record CollectorProperties(
        boolean schedulingEnabled,
        Duration pollInterval,
        Duration staleRunTimeout,
        boolean allowPrivateNetworks,
        Path credentialsKeysetPath) {}
