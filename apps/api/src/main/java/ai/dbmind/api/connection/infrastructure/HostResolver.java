package ai.dbmind.api.connection.infrastructure;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.List;

/** DNS lookups, behind an interface so the host policy can be tested without real DNS. */
interface HostResolver {

    List<InetAddress> addresses(String host) throws UnknownHostException;

    /** Targets of the {@code _mongodb._tcp.<host>} SRV record used by {@code mongodb+srv://} strings. */
    List<String> mongoSrvTargets(String host) throws UnknownHostException;
}
