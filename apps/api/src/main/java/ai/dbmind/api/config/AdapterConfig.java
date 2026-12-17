package ai.dbmind.api.config;

import ai.dbmind.adapter.mongodb.MongoAdapter;
import ai.dbmind.adapter.postgres.PostgresAdapter;
import ai.dbmind.adapter.spi.AdapterRegistry;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class AdapterConfig {

    @Bean
    AdapterRegistry adapterRegistry() {
        return new AdapterRegistry(List.of(new PostgresAdapter(), new MongoAdapter()));
    }
}
