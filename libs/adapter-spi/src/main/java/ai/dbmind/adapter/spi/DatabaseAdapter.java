package ai.dbmind.adapter.spi;

import ai.dbmind.adapter.spi.schema.SchemaModel;
import ai.dbmind.adapter.spi.stats.DatabaseStats;

/**
 * One implementation per database engine. Adapters are independent of each other and of Spring.
 *
 * <p>Methods for capabilities an engine lacks throw {@link UnsupportedCapabilityException}.
 * Statistics and execution plans are added here as later phases land.
 */
public interface DatabaseAdapter {

    DatabaseType type();

    /** Connect with the given credentials, check permissions, and report what is available. */
    ConnectionTestResult testConnection(ConnectionConfig config);

    /**
     * Reads the database's structure: entities, fields, indexes and relationships. Only metadata is
     * read, never row contents (documents may be sampled to infer their shape).
     *
     * @throws DiscoveryException when the database cannot be reached or read
     */
    default SchemaModel discoverSchema(ConnectionConfig config) {
        throw new UnsupportedCapabilityException(Capability.DISCOVER_SCHEMA, type() + " discovery is not implemented yet");
    }

    /**
     * Reads size, counts and activity from the engine's own statistics (never by scanning data).
     * A metric that cannot be read is reported as unavailable with a reason, not left out.
     *
     * @throws DiscoveryException when the database cannot be reached at all
     */
    default DatabaseStats collectStats(ConnectionConfig config) {
        throw new UnsupportedCapabilityException(Capability.DATABASE_STATS, type() + " statistics are not implemented yet");
    }
}
