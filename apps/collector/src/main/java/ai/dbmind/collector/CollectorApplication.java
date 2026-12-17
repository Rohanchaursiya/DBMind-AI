package ai.dbmind.collector;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Runs schema discovery and (from Phase 2) telemetry collection against customer databases.
 * Jobs are added as the discovery and telemetry features land.
 */
@SpringBootApplication
@EnableScheduling
public class CollectorApplication {

    public static void main(String[] args) {
        SpringApplication.run(CollectorApplication.class, args);
    }
}
