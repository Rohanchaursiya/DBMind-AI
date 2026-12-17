package ai.dbmind.api.connection.application;

import ai.dbmind.api.connection.domain.ConnectionName;
import ai.dbmind.api.connection.domain.DatabaseConnection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port: connection storage. Every lookup is scoped to a workspace. */
public interface Connections {

    void add(DatabaseConnection connection);

    void update(DatabaseConnection connection);

    void delete(DatabaseConnection connection);

    Optional<DatabaseConnection> find(UUID workspaceId, UUID connectionId);

    /** By name, case-insensitive. */
    List<DatabaseConnection> findAll(UUID workspaceId);

    boolean nameExists(UUID workspaceId, ConnectionName name, UUID excludingConnectionId);
}
