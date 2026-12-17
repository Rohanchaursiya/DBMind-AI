package ai.dbmind.api.connection.infrastructure;

import ai.dbmind.api.connection.domain.ConnectionSecret;
import ai.dbmind.api.connection.domain.Endpoint;
import ai.dbmind.api.connection.domain.HostNotAllowedException;
import ai.dbmind.api.connection.domain.MongoConnectionString;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Server-side request forgery guard. Users choose the hosts DBMind connects to, so every host is
 * resolved and its addresses checked before connecting:
 *
 * <ul>
 *   <li>always refused: link-local (incl. the 169.254.169.254 cloud metadata service), multicast,
 *       "any" and other reserved addresses;
 *   <li>refused unless {@code allowPrivateNetworks}: loopback, private (10/8, 172.16/12,
 *       192.168/16), carrier-grade NAT (100.64/10) and IPv6 unique-local addresses.
 * </ul>
 *
 * <p>The database driver resolves the name again when it connects, so a DNS record that changes in
 * between (DNS rebinding) could still slip through. The production deployment therefore also blocks
 * these ranges with network egress rules; this check is the first line, not the only one.
 */
@Component
class HostPolicy {

    private final HostResolver resolver;
    private final ConnectionTestProperties properties;

    HostPolicy(HostResolver resolver, ConnectionTestProperties properties) {
        this.resolver = resolver;
        this.properties = properties;
    }

    /** Throws {@link HostNotAllowedException} when any host of the endpoint is on a blocked network. */
    void check(Endpoint endpoint, ConnectionSecret secret) throws UnknownHostException {
        for (String host : hostsOf(endpoint, secret)) {
            for (InetAddress address : resolver.addresses(host)) {
                if (!allowed(address)) {
                    throw new HostNotAllowedException(host);
                }
            }
        }
    }

    private List<String> hostsOf(Endpoint endpoint, ConnectionSecret secret) throws UnknownHostException {
        return switch (endpoint) {
            case Endpoint.Postgres postgres -> List.of(postgres.host());
            case Endpoint.Mongo mongo -> {
                var parsed = MongoConnectionString.parse(secret.value());
                List<String> hosts = Arrays.stream(parsed.hosts().split(","))
                        .map(HostPolicy::withoutPort)
                        .toList();
                if (!parsed.srv()) {
                    yield hosts;
                }
                var targets = new ArrayList<String>();
                for (String srvName : hosts) {
                    targets.addAll(resolver.mongoSrvTargets(srvName));
                }
                yield targets;
            }
        };
    }

    boolean allowed(InetAddress address) {
        if (address.isAnyLocalAddress() || address.isLinkLocalAddress() || address.isMulticastAddress()
                || isReserved(address)) {
            return false;
        }
        boolean privateRange = address.isLoopbackAddress() || address.isSiteLocalAddress()
                || isCarrierGradeNat(address) || isUniqueLocalIpv6(address);
        return !privateRange || properties.allowPrivateNetworks();
    }

    private static boolean isCarrierGradeNat(InetAddress address) {
        byte[] b = address.getAddress();
        return address instanceof Inet4Address && (b[0] & 0xFF) == 100 && (b[1] & 0xC0) == 64;
    }

    private static boolean isUniqueLocalIpv6(InetAddress address) {
        return address instanceof Inet6Address && (address.getAddress()[0] & 0xFE) == 0xFC;
    }

    /** 0.0.0.0/8, 240.0.0.0/4 (incl. broadcast). */
    private static boolean isReserved(InetAddress address) {
        if (!(address instanceof Inet4Address)) {
            return false;
        }
        int first = address.getAddress()[0] & 0xFF;
        return first == 0 || first >= 240;
    }

    private static String withoutPort(String hostAndPort) {
        String host = hostAndPort.strip();
        if (host.startsWith("[")) { // [ipv6]:port
            return host.substring(1, host.indexOf(']'));
        }
        int colon = host.lastIndexOf(':');
        return colon > 0 && host.indexOf(':') == colon ? host.substring(0, colon) : host;
    }
}
