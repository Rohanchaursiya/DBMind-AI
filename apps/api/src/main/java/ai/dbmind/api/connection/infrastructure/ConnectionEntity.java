package ai.dbmind.api.connection.infrastructure;

import ai.dbmind.api.connection.domain.ConnectionName;
import ai.dbmind.api.connection.domain.ConnectionStatus;
import ai.dbmind.api.connection.domain.DatabaseConnection;
import ai.dbmind.api.connection.domain.DatabaseKind;
import ai.dbmind.api.connection.domain.Endpoint;
import ai.dbmind.api.connection.domain.Environment;
import ai.dbmind.api.connection.domain.SealedSecret;
import ai.dbmind.api.connection.domain.Tags;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "db_connections")
class ConnectionEntity {

    @Id
    private UUID id;

    @Column(name = "workspace_id", nullable = false, updatable = false)
    private UUID workspaceId;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "db_type", nullable = false, updatable = false)
    private DatabaseKind type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Environment environment;

    /** Postgres host, or the host list of a MongoDB connection string. */
    private String host;

    /** Postgres only. */
    private Integer port;

    @Column(name = "database_name")
    private String databaseName;

    private String username;

    @Column(name = "tls_enabled", nullable = false)
    private boolean tls;

    @Column(name = "credentials_encrypted", nullable = false)
    private byte[] credentialsEncrypted;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ConnectionStatus status;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false)
    private String[] capabilities;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false)
    private String[] tags;

    @Column(name = "last_checked_at")
    private Instant lastCheckedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ConnectionEntity() {}

    static ConnectionEntity from(DatabaseConnection connection) {
        var entity = new ConnectionEntity();
        entity.id = connection.id();
        entity.workspaceId = connection.workspaceId();
        entity.type = connection.kind();
        entity.createdAt = connection.createdAt();
        entity.capabilities = new String[0];
        entity.copyFrom(connection);
        return entity;
    }

    void copyFrom(DatabaseConnection connection) {
        name = connection.name().value();
        environment = connection.environment();
        tags = connection.tags().values().toArray(String[]::new);
        switch (connection.endpoint()) {
            case Endpoint.Postgres postgres -> {
                host = postgres.host();
                port = postgres.port();
                username = postgres.username();
            }
            case Endpoint.Mongo mongo -> {
                host = mongo.hosts();
                port = null;
                username = mongo.username();
            }
        }
        databaseName = connection.endpoint().databaseName();
        tls = connection.endpoint().tls();
        credentialsEncrypted = connection.secret().ciphertext();
        status = connection.status();
        lastCheckedAt = connection.lastCheckedAt();
        updatedAt = connection.updatedAt();
    }

    DatabaseConnection toDomain() {
        Endpoint endpoint = switch (type) {
            case POSTGRESQL -> new Endpoint.Postgres(host, port, databaseName, username, tls);
            case MONGODB -> new Endpoint.Mongo(host, username, databaseName, tls);
        };
        return DatabaseConnection.restore(id, workspaceId, ConnectionName.of(name), environment,
                Tags.of(List.of(tags)), endpoint, new SealedSecret(credentialsEncrypted), status, lastCheckedAt,
                createdAt, updatedAt);
    }
}
