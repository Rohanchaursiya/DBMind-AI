package ai.dbmind.adapter.spi;

/**
 * One implementation per database engine. Adapters are independent of each other and of Spring.
 *
 * <p>Methods for capabilities an engine lacks throw {@link UnsupportedCapabilityException}.
 * Schema discovery, stats and execution plans are added here as each phase lands.
 */
public interface DatabaseAdapter {

    DatabaseType type();

    /** Connect with the given credentials, check permissions, and report what is available. */
    ConnectionTestResult testConnection(ConnectionConfig config);
}
