package ai.dbmind.api.discovery.application;

import ai.dbmind.api.connection.api.ConnectionDirectory;
import ai.dbmind.api.discovery.domain.DiscoveryRun;
import ai.dbmind.api.shared.error.NotFoundException;
import ai.dbmind.api.shared.id.IdGenerator;
import ai.dbmind.api.shared.security.CurrentUser;
import ai.dbmind.api.workspace.api.WorkspaceAccess;
import ai.dbmind.api.workspace.api.WorkspaceRole;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Queues a discovery run: by hand (members and above) or when a connection is created or changed. */
@Service
public class StartDiscovery {

    private final DiscoveryRuns runs;
    private final ConnectionDirectory connections;
    private final WorkspaceAccess access;
    private final CurrentUser currentUser;
    private final IdGenerator ids;
    private final Clock clock;

    StartDiscovery(DiscoveryRuns runs, ConnectionDirectory connections, WorkspaceAccess access,
            CurrentUser currentUser, IdGenerator ids, Clock clock) {
        this.runs = runs;
        this.connections = connections;
        this.access = access;
        this.currentUser = currentUser;
        this.ids = ids;
        this.clock = clock;
    }

    @Transactional
    public DiscoveryRun byUser(UUID workspaceId, UUID connectionId) {
        access.require(workspaceId, WorkspaceRole.MEMBER);
        if (!connections.exists(workspaceId, connectionId)) {
            throw new NotFoundException("connection.not_found", "This connection does not exist.");
        }
        return runs.enqueue(DiscoveryRun.queue(ids.newId(), workspaceId, connectionId, DiscoveryRun.Trigger.MANUAL,
                currentUser.id(), clock.instant()));
    }

    /** Called by the system (no user session), e.g. after a connection was created. */
    @Transactional
    public DiscoveryRun bySystem(UUID workspaceId, UUID connectionId, DiscoveryRun.Trigger trigger) {
        return runs.enqueue(DiscoveryRun.queue(ids.newId(), workspaceId, connectionId, trigger, null, clock.instant()));
    }
}
