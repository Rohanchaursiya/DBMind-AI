package ai.dbmind.api.connection.infrastructure;

import ai.dbmind.api.connection.application.Connections;
import ai.dbmind.api.connection.domain.ConnectionName;
import ai.dbmind.api.connection.domain.DatabaseConnection;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class JpaConnections implements Connections {

    private final ConnectionJpaRepository repository;
    private final EntityManager entityManager;

    JpaConnections(ConnectionJpaRepository repository, EntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Override
    public void add(DatabaseConnection connection) {
        entityManager.persist(ConnectionEntity.from(connection));
    }

    @Override
    public void update(DatabaseConnection connection) {
        repository.findByWorkspaceIdAndId(connection.workspaceId(), connection.id())
                .orElseThrow(() -> new IllegalStateException("Connection does not exist: " + connection.id()))
                .copyFrom(connection);
    }

    @Override
    public void delete(DatabaseConnection connection) {
        repository.findByWorkspaceIdAndId(connection.workspaceId(), connection.id()).ifPresent(repository::delete);
    }

    @Override
    public Optional<DatabaseConnection> find(UUID workspaceId, UUID connectionId) {
        return repository.findByWorkspaceIdAndId(workspaceId, connectionId).map(ConnectionEntity::toDomain);
    }

    @Override
    public List<DatabaseConnection> findAll(UUID workspaceId) {
        return repository.findAllInWorkspace(workspaceId).stream().map(ConnectionEntity::toDomain).toList();
    }

    @Override
    public boolean nameExists(UUID workspaceId, ConnectionName name, UUID excludingConnectionId) {
        return repository.nameExists(workspaceId, name.value(), excludingConnectionId);
    }
}
