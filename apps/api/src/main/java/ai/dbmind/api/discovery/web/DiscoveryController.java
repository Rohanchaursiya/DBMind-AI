package ai.dbmind.api.discovery.web;

import ai.dbmind.api.discovery.application.DiscoveryQueries;
import ai.dbmind.api.discovery.application.StartDiscovery;
import ai.dbmind.api.discovery.domain.DiscoveryRun;
import ai.dbmind.contract.api.DiscoveryApi;
import ai.dbmind.contract.model.DiscoveryRunList;
import java.net.URI;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
class DiscoveryController implements DiscoveryApi {

    private final StartDiscovery startDiscovery;
    private final DiscoveryQueries queries;

    DiscoveryController(StartDiscovery startDiscovery, DiscoveryQueries queries) {
        this.startDiscovery = startDiscovery;
        this.queries = queries;
    }

    @Override
    public ResponseEntity<ai.dbmind.contract.model.DiscoveryRun> startDiscovery(UUID workspaceId, UUID connectionId) {
        DiscoveryRun run = startDiscovery.byUser(workspaceId, connectionId);
        return ResponseEntity.accepted()
                .location(URI.create("/api/v1/workspaces/%s/connections/%s/discoveries/%s"
                        .formatted(workspaceId, connectionId, run.id())))
                .body(toDto(run));
    }

    @Override
    public ResponseEntity<DiscoveryRunList> listDiscoveryRuns(UUID workspaceId, UUID connectionId, Integer limit) {
        return ResponseEntity.ok(new DiscoveryRunList(
                queries.recent(workspaceId, connectionId, limit).stream().map(DiscoveryController::toDto).toList()));
    }

    @Override
    public ResponseEntity<ai.dbmind.contract.model.DiscoveryRun> getDiscoveryRun(UUID workspaceId, UUID connectionId,
            UUID runId) {
        return ResponseEntity.ok(toDto(queries.get(workspaceId, connectionId, runId)));
    }

    private static ai.dbmind.contract.model.DiscoveryRun toDto(DiscoveryRun run) {
        return new ai.dbmind.contract.model.DiscoveryRun(
                run.id(),
                run.connectionId(),
                ai.dbmind.contract.model.DiscoveryRun.StatusEnum.fromValue(run.status().name()),
                ai.dbmind.contract.model.DiscoveryRun.TriggerEnum.fromValue(run.trigger().name()),
                utc(run.queuedAt()),
                utc(run.startedAt()),
                utc(run.finishedAt()),
                run.entityCount(),
                run.changed(),
                run.error());
    }

    private static OffsetDateTime utc(Instant instant) {
        return instant == null ? null : instant.atOffset(ZoneOffset.UTC);
    }
}
