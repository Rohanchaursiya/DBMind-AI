package ai.dbmind.api.discovery.application;

import ai.dbmind.api.discovery.domain.DiscoveryRun;
import ai.dbmind.api.discovery.domain.DiscoveryRunNotFoundException;
import ai.dbmind.api.shared.pagination.PageQuery;
import ai.dbmind.api.workspace.api.WorkspaceAccess;
import ai.dbmind.api.workspace.api.WorkspaceRole;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DiscoveryQueries {

    private final DiscoveryRuns runs;
    private final WorkspaceAccess access;

    DiscoveryQueries(DiscoveryRuns runs, WorkspaceAccess access) {
        this.runs = runs;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public List<DiscoveryRun> recent(UUID workspaceId, UUID connectionId, Integer limit) {
        access.require(workspaceId, WorkspaceRole.VIEWER);
        return runs.recent(workspaceId, connectionId, PageQuery.of(limit, null).limit());
    }

    @Transactional(readOnly = true)
    public DiscoveryRun get(UUID workspaceId, UUID connectionId, UUID runId) {
        access.require(workspaceId, WorkspaceRole.VIEWER);
        return runs.find(workspaceId, connectionId, runId).orElseThrow(DiscoveryRunNotFoundException::new);
    }
}
