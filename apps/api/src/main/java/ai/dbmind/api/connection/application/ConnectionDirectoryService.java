package ai.dbmind.api.connection.application;

import ai.dbmind.api.connection.api.ConnectionDirectory;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ConnectionDirectoryService implements ConnectionDirectory {

    private final Connections connections;

    ConnectionDirectoryService(Connections connections) {
        this.connections = connections;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean exists(UUID workspaceId, UUID connectionId) {
        return connections.find(workspaceId, connectionId).isPresent();
    }
}
