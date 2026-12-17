package ai.dbmind.adapter.spi;

/**
 * Features an adapter may or may not support for a given engine, version and set of permissions.
 * The UI uses these to say "not available" instead of showing zeros.
 */
public enum Capability {
    TEST_CONNECTION,
    DISCOVER_SCHEMA,
    INDEXES,
    DATABASE_STATS,
    QUERY_STATS,
    ACTIVE_CONNECTIONS,
    EXECUTION_PLAN,
    READ_ONLY_QUERY
}
