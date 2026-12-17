package ai.dbmind.api.identity.infrastructure;

import ai.dbmind.api.identity.application.IdentityProperties;
import ai.dbmind.api.identity.application.SessionProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({IdentityProperties.class, SessionProperties.class})
class IdentityConfig {}
