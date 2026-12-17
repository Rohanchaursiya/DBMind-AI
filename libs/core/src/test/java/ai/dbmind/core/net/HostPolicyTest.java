package ai.dbmind.core.net;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class HostPolicyTest {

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

    private final HostPolicy cloud = new HostPolicy(FAKE_DNS, false);
    private final HostPolicy selfHosted = new HostPolicy(FAKE_DNS, true);

    @Test
    void publicHostsAreAllowed() {
        assertThatCode(() -> cloud.check(List.of("db.example.com:5432"), false)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"169.254.169.254", "rebind.example.com", "0.0.0.0", "224.0.0.1", "255.255.255.255",
            "fe80::1", "::"})
    void reservedAddressesAreAlwaysRefused(String host) {
        assertThatThrownBy(() -> selfHosted.check(List.of(host), false)).isInstanceOf(BlockedHostException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"127.0.0.1", "localhost", "10.0.0.5", "172.16.4.4", "192.168.1.1", "100.64.0.1",
            "internal.example.com", "fd00::1", "::1"})
    void privateNetworksAreRefusedUnlessAllowed(String host) {
        assertThatThrownBy(() -> cloud.check(List.of(host), false)).isInstanceOf(BlockedHostException.class);
        assertThatCode(() -> selfHosted.check(List.of(host), false)).doesNotThrowAnyException();
    }

    @Test
    void everyHostIsChecked() {
        assertThatThrownBy(() -> cloud.check(List.of("db.example.com:27017", "10.0.0.7:27018"), false))
                .isInstanceOf(BlockedHostException.class)
                .hasMessageContaining("10.0.0.7");
    }

    @Test
    void srvTargetsAreCheckedNotJustTheSrvName() {
        assertThatThrownBy(() -> cloud.check(List.of("cluster0.mongodb.net"), true))
                .isInstanceOf(BlockedHostException.class)
                .extracting("host").isEqualTo("shard-b.mongodb.net");
    }

    @Test
    void portsAndIpv6BracketsAreStripped() {
        assertThat(HostPolicy.withoutPort("db:5432")).isEqualTo("db");
        assertThat(HostPolicy.withoutPort("[fd00::1]:5432")).isEqualTo("fd00::1");
        assertThat(HostPolicy.withoutPort("fd00::1")).isEqualTo("fd00::1");
    }
}
