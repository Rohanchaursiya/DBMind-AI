package ai.dbmind.core.net;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Server-side request forgery guard, shared by every process that connects to customer databases
 * (the API when testing, the collector when discovering). Users choose the hosts, so each one is
 * resolved and its addresses checked before connecting:
 *
 * <ul>
 *   <li>always refused: link-local (incl. the 169.254.169.254 cloud metadata service), multicast,
 *       "any" and other reserved addresses;
 *   <li>refused unless {@code allowPrivateNetworks}: loopback, private (10/8, 172.16/12,
 *       192.168/16), carrier-grade NAT (100.64/10) and IPv6 unique-local addresses.
 * </ul>
 *
 * <p>Drivers resolve names again when they connect, so a DNS record that changes in between (DNS
 * rebinding) could slip through. Deployments therefore also block these ranges with network egress
 * rules; this check is the first line, not the only one.
 */
public final class HostPolicy {

    private final HostResolver resolver;
    private final boolean allowPrivateNetworks;

    public HostPolicy(HostResolver resolver, boolean allowPrivateNetworks) {
        this.resolver = Objects.requireNonNull(resolver, "resolver");
        this.allowPrivateNetworks = allowPrivateNetworks;
    }

    /**
     * @param hosts    host names or literals, with or without {@code :port}
     * @param mongoSrv the hosts are {@code mongodb+srv} names: check the SRV targets they point to
     * @throws BlockedHostException when any address is not allowed
     */
    public void check(List<String> hosts, boolean mongoSrv) throws UnknownHostException {
        List<String> targets = new ArrayList<>();
        for (String host : hosts) {
            String name = withoutPort(host);
            targets.addAll(mongoSrv ? resolver.mongoSrvTargets(name) : List.of(name));
        }
        for (String target : targets) {
            for (InetAddress address : resolver.addresses(target)) {
                if (!allowed(address)) {
                    throw new BlockedHostException(target);
                }
            }
        }
    }

    public boolean allowed(InetAddress address) {
        if (address.isAnyLocalAddress() || address.isLinkLocalAddress() || address.isMulticastAddress()
                || isReserved(address)) {
            return false;
        }
        boolean privateRange = address.isLoopbackAddress() || address.isSiteLocalAddress()
                || isCarrierGradeNat(address) || isUniqueLocalIpv6(address);
        return !privateRange || allowPrivateNetworks;
    }

    private static boolean isCarrierGradeNat(InetAddress address) {
        byte[] b = address.getAddress();
        return address instanceof Inet4Address && (b[0] & 0xFF) == 100 && (b[1] & 0xC0) == 64;
    }

    private static boolean isUniqueLocalIpv6(InetAddress address) {
        return address instanceof Inet6Address && (address.getAddress()[0] & 0xFE) == 0xFC;
    }

    /** 0.0.0.0/8 and 240.0.0.0/4 (incl. broadcast). */
    private static boolean isReserved(InetAddress address) {
        if (!(address instanceof Inet4Address)) {
            return false;
        }
        int first = address.getAddress()[0] & 0xFF;
        return first == 0 || first >= 240;
    }

    static String withoutPort(String hostAndPort) {
        String host = hostAndPort.strip();
        if (host.startsWith("[")) { // [ipv6]:port
            return host.substring(1, host.indexOf(']'));
        }
        int colon = host.lastIndexOf(':');
        return colon > 0 && host.indexOf(':') == colon ? host.substring(0, colon) : host;
    }
}
