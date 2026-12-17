package ai.dbmind.api.connection.infrastructure;

import ai.dbmind.adapter.mongodb.MongoAdapter;
import ai.dbmind.adapter.postgres.PostgresAdapter;
import ai.dbmind.adapter.spi.AdapterRegistry;
import ai.dbmind.core.net.DnsHostResolver;
import ai.dbmind.core.net.HostPolicy;
import ai.dbmind.core.net.HostResolver;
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

    @Bean
    HostResolver hostResolver() {
        return new DnsHostResolver();
    }

    @Bean
    HostPolicy hostPolicy(HostResolver resolver, ConnectionTestProperties properties) {
        return new HostPolicy(resolver, properties.allowPrivateNetworks());
    }
}
