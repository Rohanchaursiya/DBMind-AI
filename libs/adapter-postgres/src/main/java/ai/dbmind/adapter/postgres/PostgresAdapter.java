package ai.dbmind.adapter.postgres;

import ai.dbmind.adapter.spi.Capability;
import ai.dbmind.adapter.spi.ConnectionConfig;
import ai.dbmind.adapter.spi.ConnectionTestResult;
import ai.dbmind.adapter.spi.DatabaseAdapter;
import ai.dbmind.adapter.spi.DatabaseType;
import ai.dbmind.adapter.spi.DiscoveryException;
import ai.dbmind.adapter.spi.schema.SchemaModel;
import ai.dbmind.adapter.spi.stats.DatabaseStats;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Properties;

public class PostgresAdapter implements DatabaseAdapter {

    static final int CONNECT_TIMEOUT_SECONDS = 10;
    static final String STATEMENT_TIMEOUT = "5s";
    /** Catalog queries on databases with many objects take longer than a connection test. */
    static final String DISCOVERY_STATEMENT_TIMEOUT = "60s";

    @Override
    public DatabaseType type() {
        return DatabaseType.POSTGRESQL;
    }

    @Override
    public ConnectionTestResult testConnection(ConnectionConfig config) {
        try (Connection conn = open(config)) {
            var capabilities = EnumSet.of(Capability.TEST_CONNECTION, Capability.DISCOVER_SCHEMA,
                    Capability.INDEXES, Capability.DATABASE_STATS, Capability.EXECUTION_PLAN,
                    Capability.READ_ONLY_QUERY);
            var warnings = new ArrayList<String>();

            String version = queryString(conn, "SHOW server_version");

            if (queryBool(conn, "SELECT pg_has_role(current_user, 'pg_monitor', 'member')")
                    || queryBool(conn, "SELECT rolsuper FROM pg_roles WHERE rolname = current_user")) {
                capabilities.add(Capability.ACTIVE_CONNECTIONS);
            } else {
                warnings.add("Grant the pg_monitor role to see other sessions' activity and query statistics.");
            }

            if (queryBool(conn, "SELECT EXISTS (SELECT 1 FROM pg_extension WHERE extname = 'pg_stat_statements')")) {
                if (capabilities.contains(Capability.ACTIVE_CONNECTIONS)) {
                    capabilities.add(Capability.QUERY_STATS);
                }
            } else {
                warnings.add("pg_stat_statements is not installed; query analytics will be unavailable.");
            }

            warnings.addAll(writePrivilegeWarnings(conn));

            return new ConnectionTestResult(true, version, capabilities, List.copyOf(warnings), null);
        } catch (SQLException e) {
            // SQLState + message only: the driver never puts the password in exception messages.
            return ConnectionTestResult.failed("[%s] %s".formatted(e.getSQLState(), e.getMessage()));
        }
    }

    @Override
    public SchemaModel discoverSchema(ConnectionConfig config) {
        try (Connection conn = open(config, DISCOVERY_STATEMENT_TIMEOUT)) {
            return new PostgresSchemaReader(conn).read();
        } catch (SQLException e) {
            throw new DiscoveryException("[%s] %s".formatted(e.getSQLState(), e.getMessage()), e);
        }
    }

    @Override
    public DatabaseStats collectStats(ConnectionConfig config) {
        try (Connection conn = open(config)) {
            return new PostgresStatsReader(conn).read();
        } catch (SQLException e) {
            throw new DiscoveryException("[%s] %s".formatted(e.getSQLState(), e.getMessage()), e);
        }
    }

    private static List<String> writePrivilegeWarnings(Connection conn) throws SQLException {
        var warnings = new ArrayList<String>();
        if (queryBool(conn, "SELECT rolsuper FROM pg_roles WHERE rolname = current_user")) {
            warnings.add("This account is a superuser. Use a dedicated read-only account.");
        } else if (queryBool(conn, """
                SELECT EXISTS (
                  SELECT 1 FROM information_schema.table_privileges
                  WHERE grantee = current_user
                    AND privilege_type IN ('INSERT', 'UPDATE', 'DELETE', 'TRUNCATE'))
                """)) {
            warnings.add("This account can modify data. DBMind only reads, but a read-only account is recommended.");
        }
        return warnings;
    }

    /** Every session DBMind opens is read-only and time-limited, whatever the account allows. */
    static Connection open(ConnectionConfig config) throws SQLException {
        return open(config, STATEMENT_TIMEOUT);
    }

    static Connection open(ConnectionConfig config, String statementTimeout) throws SQLException {
        var props = new Properties();
        props.setProperty("user", config.username());
        if (config.password() != null) {
            props.setProperty("password", new String(config.password()));
        }
        props.setProperty("connectTimeout", String.valueOf(CONNECT_TIMEOUT_SECONDS));
        props.setProperty("socketTimeout", "90");
        props.setProperty("ApplicationName", "DBMind AI");
        props.setProperty("readOnly", "true");
        props.setProperty("options", "-c statement_timeout=" + statementTimeout
                + " -c default_transaction_read_only=on");
        props.setProperty("sslmode", config.tls() ? "verify-full" : "prefer");

        String url = "jdbc:postgresql://%s:%d/%s".formatted(config.host(), config.port(), config.database());
        return DriverManager.getConnection(url, props);
    }

    private static String queryString(Connection conn, String sql) throws SQLException {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getString(1) : null;
        }
    }

    private static boolean queryBool(Connection conn, String sql) throws SQLException {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() && rs.getBoolean(1);
        }
    }
}
