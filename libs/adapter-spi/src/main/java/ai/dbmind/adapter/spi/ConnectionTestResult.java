package ai.dbmind.adapter.spi;

import java.util.List;
import java.util.Set;

/**
 * Outcome of validating a connection: whether it works, the server version, which capabilities
 * the granted permissions allow, and human-readable warnings (e.g. "pg_stat_statements not installed").
 */
public record ConnectionTestResult(
        boolean ok,
        String serverVersion,
        Set<Capability> capabilities,
        List<String> warnings,
        String error) {

    public static ConnectionTestResult failed(String error) {
        return new ConnectionTestResult(false, null, Set.of(), List.of(), error);
    }
}
