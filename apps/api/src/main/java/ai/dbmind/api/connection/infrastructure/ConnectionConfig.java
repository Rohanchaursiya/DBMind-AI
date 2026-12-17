package ai.dbmind.api.connection.infrastructure;

import ai.dbmind.adapter.mongodb.MongoAdapter;
import ai.dbmind.adapter.postgres.PostgresAdapter;
import ai.dbmind.adapter.spi.AdapterRegistry;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({CredentialProperties.class, ConnectionTestProperties.class})
class ConnectionConfig {

    /** One adapter per database engine; adding an engine means adding it here. */
    @Bean
    AdapterRegistry adapterRegistry() {
        return new AdapterRegistry(List.of(new PostgresAdapter(), new MongoAdapter()));
    }
}
