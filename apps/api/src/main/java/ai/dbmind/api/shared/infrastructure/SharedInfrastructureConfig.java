package ai.dbmind.api.shared.infrastructure;

import ai.dbmind.api.shared.id.IdGenerator;
import ai.dbmind.api.shared.id.UuidV7Generator;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class SharedInfrastructureConfig {

    /** Inject this instead of calling {@code Instant.now()}, so time-based logic is testable. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    IdGenerator idGenerator(Clock clock) {
        return new UuidV7Generator(clock);
    }
}
