package ai.dbmind.collector.config;

import ai.dbmind.adapter.mongodb.MongoAdapter;
import ai.dbmind.adapter.postgres.PostgresAdapter;
import ai.dbmind.adapter.spi.AdapterRegistry;
import ai.dbmind.core.net.DnsHostResolver;
import ai.dbmind.core.net.HostPolicy;
import java.time.Clock;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration(proxyBeanMethods = false)
class CollectorConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    AdapterRegistry adapterRegistry() {
        return new AdapterRegistry(List.of(new PostgresAdapter(), new MongoAdapter()));
    }

    /** The same SSRF policy the API applies when testing connections. */
    @Bean
    HostPolicy hostPolicy(CollectorProperties properties) {
        return new HostPolicy(new DnsHostResolver(), properties.allowPrivateNetworks());
    }

    /** Tests turn scheduling off and drive the worker directly. */
    @Configuration(proxyBeanMethods = false)
    @EnableScheduling
    @ConditionalOnProperty(name = "dbmind.collector.scheduling-enabled", havingValue = "true", matchIfMissing = true)
    static class Scheduling {}
}
