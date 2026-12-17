package ai.dbmind.api.connection.infrastructure;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.dbmind.api.connection.domain.ConnectionSecret;
import ai.dbmind.api.connection.domain.Endpoint;
import ai.dbmind.api.connection.domain.HostNotAllowedException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class HostPolicyTest {

    private static final ConnectionSecret PASSWORD = new ConnectionSecret.Password("pw");

    /** Resolves names from a fixed table; anything else is an IP literal. */
    private static final HostResolver FAKE_DNS = new HostResolver() {
        private final Map<String, String> table = Map.of(
                "db.example.com", "203.0.113.10",
                "rebind.example.com", "169.254.169.254",
                "internal.example.com", "10.1.2.3",
                "shard-a.mongodb.net", "203.0.113.20",
                "shard-b.mongodb.net", "10.9.9.9");

        @Override
        public List<InetAddress> addresses(String host) throws UnknownHostException {
            return List.of(InetAddress.getByName(table.getOrDefault(host, host)));
        }

        @Override
        public List<String> mongoSrvTargets(String host) {
            return host.equals("cluster0.mongodb.net") ? List.of("shard-a.mongodb.net", "shard-b.mongodb.net")
                    : List.of("shard-a.mongodb.net");
        }
    };

    private final HostPolicy cloud = policy(false);
    private final HostPolicy selfHosted = policy(true);

    @Test
    void publicHostsAreAllowed() {
        assertThatCode(() -> cloud.check(postgres("db.example.com"), PASSWORD)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"169.254.169.254", "rebind.example.com", "0.0.0.0", "224.0.0.1", "255.255.255.255",
            "fe80::1", "::"})
    void reservedAddressesAreAlwaysRefused(String host) {
        assertThatThrownBy(() -> selfHosted.check(postgres(host), PASSWORD))
                .isInstanceOf(HostNotAllowedException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"127.0.0.1", "localhost", "10.0.0.5", "172.16.4.4", "192.168.1.1", "100.64.0.1",
            "internal.example.com", "fd00::1", "::1"})
    void privateNetworksAreRefusedUnlessAllowed(String host) {
        assertThatThrownBy(() -> cloud.check(postgres(host), PASSWORD)).isInstanceOf(HostNotAllowedException.class);
        assertThatCode(() -> selfHosted.check(postgres(host), PASSWORD)).doesNotThrowAnyException();
    }

    @Test
    void everyMongoHostIsChecked() {
        var secret = new ConnectionSecret.ConnectionString("mongodb://u:p@db.example.com:27017,10.0.0.7:27018/x");

        assertThatThrownBy(() -> cloud.check(new Endpoint.Mongo("ignored", "u", "x", false), secret))
                .isInstanceOf(HostNotAllowedException.class)
                .hasMessageContaining("10.0.0.7");
    }

    @Test
    void srvTargetsAreCheckedNotJustTheSrvName() {
        var secret = new ConnectionSecret.ConnectionString("mongodb+srv://u:p@cluster0.mongodb.net/x");

        assertThatThrownBy(() -> cloud.check(new Endpoint.Mongo("cluster0.mongodb.net", "u", "x", true), secret))
                .isInstanceOf(HostNotAllowedException.class)
                .hasMessageContaining("shard-b.mongodb.net");
    }

    private static Endpoint postgres(String host) {
        return new Endpoint.Postgres(host, 5432, "shop", "reader", true);
    }

    private static HostPolicy policy(boolean allowPrivate) {
        return new HostPolicy(FAKE_DNS, new ConnectionTestProperties(allowPrivate, Duration.ofSeconds(5), 2));
    }
}
