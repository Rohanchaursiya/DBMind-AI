package ai.dbmind.api.connection.infrastructure;

import ai.dbmind.api.connection.domain.ConnectionSecret;
import ai.dbmind.api.connection.domain.Endpoint;
import ai.dbmind.api.connection.domain.HostNotAllowedException;
import ai.dbmind.api.connection.domain.MongoConnectionString;
import ai.dbmind.core.net.BlockedHostException;
import ai.dbmind.core.net.HostPolicy;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Component;

/** Applies the shared {@link HostPolicy} to a connection's endpoint, in the API's error language. */
@Component
class ConnectionHostGuard {

    private final HostPolicy policy;

    ConnectionHostGuard(HostPolicy policy) {
        this.policy = policy;
    }

    void check(Endpoint endpoint, ConnectionSecret secret) throws UnknownHostException {
        try {
            switch (endpoint) {
                case Endpoint.Postgres postgres -> policy.check(List.of(postgres.host()), false);
                case Endpoint.Mongo mongo -> {
                    var parsed = MongoConnectionString.parse(secret.value());
                    policy.check(Arrays.asList(parsed.hosts().split(",")), parsed.srv());
                }
            }
        } catch (BlockedHostException e) {
            throw new HostNotAllowedException(e.host());
        }
    }
}
