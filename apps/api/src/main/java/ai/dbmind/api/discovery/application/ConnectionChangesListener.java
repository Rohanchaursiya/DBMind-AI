package ai.dbmind.api.discovery.application;

import ai.dbmind.api.connection.api.ConnectionEvents.ConnectionCreated;
import ai.dbmind.api.connection.api.ConnectionEvents.ConnectionReconfigured;
import ai.dbmind.api.discovery.domain.DiscoveryRun.Trigger;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * A new or re-pointed connection is discovered automatically. Runs after the connection's
 * transaction commits, and is retried from the event log if it fails.
 */
@Component
class ConnectionChangesListener {

    private final StartDiscovery startDiscovery;

    ConnectionChangesListener(StartDiscovery startDiscovery) {
        this.startDiscovery = startDiscovery;
    }

    @ApplicationModuleListener
    void on(ConnectionCreated event) {
        startDiscovery.bySystem(event.workspaceId(), event.connectionId(), Trigger.CONNECTION_CREATED);
    }

    @ApplicationModuleListener
    void on(ConnectionReconfigured event) {
        startDiscovery.bySystem(event.workspaceId(), event.connectionId(), Trigger.CONNECTION_RECONFIGURED);
    }
}
