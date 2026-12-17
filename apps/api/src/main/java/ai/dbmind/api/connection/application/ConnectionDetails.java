package ai.dbmind.api.connection.application;

import ai.dbmind.api.connection.domain.ConnectionName;
import ai.dbmind.api.connection.domain.ConnectionSecret;
import ai.dbmind.api.connection.domain.Endpoint;
import ai.dbmind.api.connection.domain.Environment;
import ai.dbmind.api.connection.domain.MongoConnectionString;
import ai.dbmind.api.connection.domain.SecretRequiredException;
import ai.dbmind.api.connection.domain.Tags;
import java.util.List;
import java.util.Optional;

/** What a user submits to create or replace a connection. Secrets are optional on update. */
public record ConnectionDetails(String name, Environment environment, List<String> tags, Settings settings) {

    ConnectionName validName() {
        return ConnectionName.of(name);
    }

    Tags validTags() {
        return Tags.of(tags);
    }

    public sealed interface Settings permits PostgresSettings, MongoSettings {

        /** The secret, when one was submitted. */
        Optional<ConnectionSecret> secret();

        /**
         * Where to connect. For MongoDB this comes from the connection string, so when no new
         * string was submitted the current endpoint is kept and only the database name changes.
         */
        Endpoint endpoint(Optional<Endpoint> current);
    }

    public record PostgresSettings(String host, int port, String databaseName, String username, String password,
            boolean tls) implements Settings {

        @Override
        public Optional<ConnectionSecret> secret() {
            return password == null || password.isEmpty()
                    ? Optional.empty()
                    : Optional.of(new ConnectionSecret.Password(password));
        }

        @Override
        public Endpoint endpoint(Optional<Endpoint> current) {
            return new Endpoint.Postgres(host.strip(), port, databaseName.strip(), username.strip(), tls);
        }

        @Override
        public String toString() {
            return "PostgresSettings[host=%s, port=%d, databaseName=%s, username=%s, tls=%s]"
                    .formatted(host, port, databaseName, username, tls);
        }
    }

    public record MongoSettings(String connectionString, String databaseName) implements Settings {

        @Override
        public Optional<ConnectionSecret> secret() {
            return connectionString == null || connectionString.isBlank()
                    ? Optional.empty()
                    : Optional.of(new ConnectionSecret.ConnectionString(parsed().raw()));
        }

        @Override
        public Endpoint endpoint(Optional<Endpoint> current) {
            if (connectionString != null && !connectionString.isBlank()) {
                return parsed().endpoint(databaseName.strip());
            }
            return current
                    .filter(Endpoint.Mongo.class::isInstance)
                    .map(Endpoint.Mongo.class::cast)
                    .map(mongo -> new Endpoint.Mongo(mongo.hosts(), mongo.username(), databaseName.strip(), mongo.tls()))
                    .orElseThrow(SecretRequiredException::new);
        }

        private MongoConnectionString parsed() {
            return MongoConnectionString.parse(connectionString);
        }

        @Override
        public String toString() {
            return "MongoSettings[databaseName=%s]".formatted(databaseName);
        }
    }
}
