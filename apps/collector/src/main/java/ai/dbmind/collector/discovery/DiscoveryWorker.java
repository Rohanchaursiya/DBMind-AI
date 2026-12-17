package ai.dbmind.collector.discovery;

import ai.dbmind.collector.config.CollectorProperties;
import java.time.Clock;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Polls the run queue. One run at a time per collector; add collectors to discover more in parallel. */
@Component
public class DiscoveryWorker {

    private static final Logger log = LoggerFactory.getLogger(DiscoveryWorker.class);

    private final RunQueue queue;
    private final DiscoveryJob job;
    private final ConnectionSecrets secrets;
    private final CollectorProperties properties;
    private final Clock clock;

    DiscoveryWorker(RunQueue queue, DiscoveryJob job, ConnectionSecrets secrets, CollectorProperties properties,
            Clock clock) {
        this.queue = queue;
        this.job = job;
        this.secrets = secrets;
        this.properties = properties;
        this.clock = clock;
    }

    /** @return whether a run was processed */
    @Scheduled(fixedDelayString = "${dbmind.collector.poll-interval}")
    public boolean pollOnce() {
        if (!secrets.ready()) {
            log.debug("Waiting for the credential keyset before taking discovery runs");
            return false;
        }
        try {
            return queue.claimNext(clock.instant()).map(run -> {
                job.run(run);
                return true;
            }).orElse(false);
        } catch (DataAccessException e) {
            // Typically at first start, before the API has created the tables; the next poll retries.
            log.warn("Cannot read the discovery queue yet: {}", e.getMostSpecificCause().getMessage());
            return false;
        }
    }

    @Scheduled(fixedDelayString = "PT1M", initialDelayString = "PT1M")
    public void failStaleRuns() {
        Instant now = clock.instant();
        int failed = queue.failStale(now.minus(properties.staleRunTimeout()), now);
        if (failed > 0) {
            log.warn("Marked {} interrupted discovery run(s) as failed", failed);
        }
    }
}
