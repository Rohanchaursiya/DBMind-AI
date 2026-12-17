package ai.dbmind.api.connection.web;

import ai.dbmind.api.connection.application.ConnectionDetails;
import ai.dbmind.api.connection.domain.DatabaseConnection;
import ai.dbmind.api.connection.domain.Endpoint;
import ai.dbmind.api.connection.domain.TestOutcome;
import ai.dbmind.contract.model.Capability;
import ai.dbmind.contract.model.ConnectionSettings;
import ai.dbmind.contract.model.ConnectionTestResult;
import ai.dbmind.contract.model.Connection;
import ai.dbmind.contract.model.ConnectionEndpoint;
import ai.dbmind.contract.model.ConnectionInput;
import ai.dbmind.contract.model.ConnectionStatus;
import ai.dbmind.contract.model.DatabaseType;
import ai.dbmind.contract.model.Environment;
import ai.dbmind.contract.model.MongoSettings;
import ai.dbmind.contract.model.PostgresSettings;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

/** Contract DTOs to use-case input, and domain to contract DTOs. Secrets only ever travel inward. */
final class ConnectionMapper {

    private static final int POSTGRES_DEFAULT_PORT = 5432;

    private ConnectionMapper() {}

    static ConnectionDetails toDetails(ConnectionInput input) {
        return new ConnectionDetails(input.name(),
                ai.dbmind.api.connection.domain.Environment.valueOf(input.environment().name()),
                input.tags() == null ? List.of() : input.tags(), toSettings(input.settings()));
    }

    static ConnectionDetails.Settings toSettings(ConnectionSettings contractSettings) {
        return switch (contractSettings) {
            case PostgresSettings postgres -> new ConnectionDetails.PostgresSettings(postgres.host(),
                    postgres.port() == null ? POSTGRES_DEFAULT_PORT : postgres.port(), postgres.databaseName(),
                    postgres.username(), postgres.password(), postgres.tls() == null || postgres.tls());
            case MongoSettings mongo -> new ConnectionDetails.MongoSettings(mongo.connectionString(),
                    mongo.databaseName());
            default -> throw new IllegalArgumentException("Unsupported settings: " + contractSettings.getType());
        };
    }

    static ConnectionTestResult toDto(TestOutcome outcome) {
        return new ConnectionTestResult(outcome.ok(), outcome.serverVersion(), capabilities(outcome.capabilities()),
                outcome.warnings(), outcome.error(), outcome.duration().toMillis(), utc(outcome.checkedAt()));
    }

    private static List<Capability> capabilities(List<String> names) {
        return names.stream().map(Capability::fromValue).toList();
    }

    static Connection toDto(DatabaseConnection connection) {
        Endpoint endpoint = connection.endpoint();
        String hosts = switch (endpoint) {
            case Endpoint.Postgres postgres -> postgres.hosts();
            case Endpoint.Mongo mongo -> mongo.hosts();
        };
        String username = switch (endpoint) {
            case Endpoint.Postgres postgres -> postgres.username();
            case Endpoint.Mongo mongo -> mongo.username();
        };
        return new Connection(
                connection.id(),
                connection.name().value(),
                DatabaseType.fromValue(connection.kind().name()),
                Environment.fromValue(connection.environment().name()),
                ConnectionStatus.fromValue(connection.status().name()),
                connection.tags().values(),
                new ConnectionEndpoint(hosts, endpoint.databaseName(), username, endpoint.tls()),
                utc(connection.lastCheckedAt()),
                connection.serverVersion(),
                capabilities(connection.capabilities()),
                connection.lastError(),
                utc(connection.createdAt()),
                utc(connection.updatedAt()));
    }

    private static OffsetDateTime utc(Instant instant) {
        return instant == null ? null : instant.atOffset(ZoneOffset.UTC);
    }
}
