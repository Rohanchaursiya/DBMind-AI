package ai.dbmind.api.connection.domain;

/** Where a connection points, without any secret. Safe to show and to log. */
public sealed interface Endpoint permits Endpoint.Postgres, Endpoint.Mongo {

    DatabaseKind kind();

    String databaseName();

    boolean tls();

    record Postgres(String host, int port, String databaseName, String username, boolean tls) implements Endpoint {

        @Override
        public DatabaseKind kind() {
            return DatabaseKind.POSTGRESQL;
        }

        public String hosts() {
            return host + ":" + port;
        }
    }

    /** @param hosts the host list from the connection string, e.g. {@code cluster0.abc.mongodb.net} */
    record Mongo(String hosts, String username, String databaseName, boolean tls) implements Endpoint {

        @Override
        public DatabaseKind kind() {
            return DatabaseKind.MONGODB;
        }
    }
}
