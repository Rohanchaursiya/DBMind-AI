package ai.dbmind.core.net;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;
import javax.naming.NamingEnumeration;
import javax.naming.NamingException;
import javax.naming.directory.Attribute;
import javax.naming.directory.InitialDirContext;

/** System DNS, plus SRV lookups through the JDK's JNDI DNS provider. */
public final class DnsHostResolver implements HostResolver {

    @Override
    public List<InetAddress> addresses(String host) throws UnknownHostException {
        return List.of(InetAddress.getAllByName(host));
    }

    @Override
    public List<String> mongoSrvTargets(String host) throws UnknownHostException {
        var environment = new Hashtable<String, String>();
        environment.put("java.naming.factory.initial", "com.sun.jndi.dns.DnsContextFactory");
        try {
            var context = new InitialDirContext(environment);
            try {
                Attribute records = context.getAttributes("_mongodb._tcp." + host, new String[] {"SRV"}).get("SRV");
                var targets = new ArrayList<String>();
                if (records != null) {
                    NamingEnumeration<?> values = records.getAll();
                    while (values.hasMore()) {
                        // "priority weight port target."
                        String[] parts = values.next().toString().split(" ");
                        targets.add(parts[parts.length - 1].replaceAll("\\.$", ""));
                    }
                }
                return targets;
            } finally {
                context.close();
            }
        } catch (NamingException e) {
            throw new UnknownHostException("No SRV record for " + host);
        }
    }
}
