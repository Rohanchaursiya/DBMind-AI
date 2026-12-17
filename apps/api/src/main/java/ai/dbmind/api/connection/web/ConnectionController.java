package ai.dbmind.api.connection.web;

import ai.dbmind.api.connection.application.ConnectionQueries;
import ai.dbmind.api.connection.application.CreateConnection;
import ai.dbmind.api.connection.application.DeleteConnection;
import ai.dbmind.api.connection.application.TestConnectionSettings;
import ai.dbmind.api.connection.application.TestSavedConnection;
import ai.dbmind.api.connection.application.UpdateConnection;
import ai.dbmind.contract.api.ConnectionsApi;
import ai.dbmind.contract.model.Connection;
import ai.dbmind.contract.model.ConnectionInput;
import ai.dbmind.contract.model.ConnectionList;
import ai.dbmind.contract.model.ConnectionTestRequest;
import ai.dbmind.contract.model.ConnectionTestResult;
import java.net.URI;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ConnectionController implements ConnectionsApi {

    private final ConnectionQueries queries;
    private final CreateConnection createConnection;
    private final UpdateConnection updateConnection;
    private final DeleteConnection deleteConnection;
    private final TestConnectionSettings testConnectionSettings;
    private final TestSavedConnection testSavedConnection;

    ConnectionController(ConnectionQueries queries, CreateConnection createConnection,
            UpdateConnection updateConnection, DeleteConnection deleteConnection,
            TestConnectionSettings testConnectionSettings, TestSavedConnection testSavedConnection) {
        this.queries = queries;
        this.createConnection = createConnection;
        this.updateConnection = updateConnection;
        this.deleteConnection = deleteConnection;
        this.testConnectionSettings = testConnectionSettings;
        this.testSavedConnection = testSavedConnection;
    }

    @Override
    public ResponseEntity<ConnectionTestResult> testConnectionSettings(UUID workspaceId, ConnectionTestRequest request) {
        return ResponseEntity.ok(ConnectionMapper.toDto(testConnectionSettings.handle(workspaceId,
                ConnectionMapper.toSettings(request.settings()), Optional.ofNullable(request.connectionId()))));
    }

    @Override
    public ResponseEntity<ConnectionTestResult> testConnection(UUID workspaceId, UUID connectionId) {
        return ResponseEntity.ok(ConnectionMapper.toDto(testSavedConnection.handle(workspaceId, connectionId)));
    }

    @Override
    public ResponseEntity<ConnectionList> listConnections(UUID workspaceId) {
        return ResponseEntity.ok(new ConnectionList(
                queries.list(workspaceId).stream().map(ConnectionMapper::toDto).toList()));
    }

    @Override
    public ResponseEntity<Connection> createConnection(UUID workspaceId, ConnectionInput input) {
        Connection created = ConnectionMapper.toDto(
                createConnection.handle(workspaceId, ConnectionMapper.toDetails(input)));
        return ResponseEntity
                .created(URI.create("/api/v1/workspaces/%s/connections/%s".formatted(workspaceId, created.id())))
                .body(created);
    }

    @Override
    public ResponseEntity<Connection> getConnection(UUID workspaceId, UUID connectionId) {
        return ResponseEntity.ok(ConnectionMapper.toDto(queries.get(workspaceId, connectionId)));
    }

    @Override
    public ResponseEntity<Connection> updateConnection(UUID workspaceId, UUID connectionId, ConnectionInput input) {
        return ResponseEntity.ok(ConnectionMapper.toDto(
                updateConnection.handle(workspaceId, connectionId, ConnectionMapper.toDetails(input))));
    }

    @Override
    public ResponseEntity<Void> deleteConnection(UUID workspaceId, UUID connectionId) {
        deleteConnection.handle(workspaceId, connectionId);
        return ResponseEntity.noContent().build();
    }
}
