package ai.dbmind.api.overview.web;

import ai.dbmind.api.overview.application.OverviewQueries;
import ai.dbmind.contract.api.OverviewApi;
import ai.dbmind.contract.model.DatabaseOverview;
import ai.dbmind.contract.model.Metric;
import ai.dbmind.contract.model.MetricKey;
import ai.dbmind.contract.model.MetricStatus;
import ai.dbmind.contract.model.MetricUnit;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
class OverviewController implements OverviewApi {

    private final OverviewQueries queries;

    OverviewController(OverviewQueries queries) {
        this.queries = queries;
    }

    @Override
    public ResponseEntity<DatabaseOverview> getDatabaseOverview(UUID workspaceId, UUID connectionId) {
        OverviewQueries.Overview overview = queries.overview(workspaceId, connectionId);
        return ResponseEntity.ok(new DatabaseOverview(connectionId,
                overview.collectedAt() == null ? null : overview.collectedAt().atOffset(ZoneOffset.UTC),
                overview.metrics().stream()
                        .map(m -> new Metric(MetricKey.fromValue(m.key().name()),
                                MetricUnit.fromValue(m.key().unit().name()),
                                MetricStatus.fromValue(m.status().name()), m.value(), m.reason()))
                        .toList()));
    }
}
