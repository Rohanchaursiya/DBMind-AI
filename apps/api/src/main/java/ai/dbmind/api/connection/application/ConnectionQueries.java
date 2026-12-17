package ai.dbmind.api.connection.application;

import ai.dbmind.api.connection.domain.ConnectionNotFoundException;
import ai.dbmind.api.connection.domain.DatabaseConnection;
import ai.dbmind.api.workspace.api.WorkspaceAccess;
import ai.dbmind.api.workspace.api.WorkspaceRole;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read side: any workspace member may see connections (never their secrets). */
@Service
public class ConnectionQueries {

    private final Connections connections;
    private final WorkspaceAccess access;

    ConnectionQueries(Connections connections, WorkspaceAccess access) {
        this.connections = connections;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public List<DatabaseConnection> list(UUID workspaceId) {
        access.require(workspaceId, WorkspaceRole.VIEWER);
        return connections.findAll(workspaceId);
    }

    @Transactional(readOnly = true)
    public DatabaseConnection get(UUID workspaceId, UUID connectionId) {
        access.require(workspaceId, WorkspaceRole.VIEWER);
        return connections.find(workspaceId, connectionId).orElseThrow(ConnectionNotFoundException::new);
    }
}
