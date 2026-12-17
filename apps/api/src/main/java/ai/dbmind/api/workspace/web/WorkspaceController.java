package ai.dbmind.api.workspace.web;

import ai.dbmind.api.workspace.application.CreateWorkspace;
import ai.dbmind.api.workspace.application.DeleteWorkspace;
import ai.dbmind.api.workspace.application.GetWorkspace;
import ai.dbmind.api.workspace.application.ListMyWorkspaces;
import ai.dbmind.api.workspace.application.RenameWorkspace;
import ai.dbmind.api.workspace.application.WorkspaceView;
import ai.dbmind.contract.api.WorkspacesApi;
import ai.dbmind.contract.model.Workspace;
import ai.dbmind.contract.model.WorkspaceInput;
import ai.dbmind.contract.model.WorkspaceList;
import ai.dbmind.contract.model.WorkspaceRole;
import java.net.URI;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
class WorkspaceController implements WorkspacesApi {

    private final ListMyWorkspaces listMyWorkspaces;
    private final CreateWorkspace createWorkspace;
    private final GetWorkspace getWorkspace;
    private final RenameWorkspace renameWorkspace;
    private final DeleteWorkspace deleteWorkspace;

    WorkspaceController(ListMyWorkspaces listMyWorkspaces, CreateWorkspace createWorkspace, GetWorkspace getWorkspace,
            RenameWorkspace renameWorkspace, DeleteWorkspace deleteWorkspace) {
        this.listMyWorkspaces = listMyWorkspaces;
        this.createWorkspace = createWorkspace;
        this.getWorkspace = getWorkspace;
        this.renameWorkspace = renameWorkspace;
        this.deleteWorkspace = deleteWorkspace;
    }

    @Override
    public ResponseEntity<WorkspaceList> listWorkspaces() {
        return ResponseEntity.ok(new WorkspaceList(
                listMyWorkspaces.handle().stream().map(WorkspaceController::toDto).toList()));
    }

    @Override
    public ResponseEntity<Workspace> createWorkspace(WorkspaceInput input) {
        Workspace created = toDto(createWorkspace.handle(input.name()));
        return ResponseEntity.created(URI.create("/api/v1/workspaces/" + created.id())).body(created);
    }

    @Override
    public ResponseEntity<Workspace> getWorkspace(UUID workspaceId) {
        return ResponseEntity.ok(toDto(getWorkspace.handle(workspaceId)));
    }

    @Override
    public ResponseEntity<Workspace> updateWorkspace(UUID workspaceId, WorkspaceInput input) {
        return ResponseEntity.ok(toDto(renameWorkspace.handle(workspaceId, input.name())));
    }

    @Override
    public ResponseEntity<Void> deleteWorkspace(UUID workspaceId) {
        deleteWorkspace.handle(workspaceId);
        return ResponseEntity.noContent().build();
    }

    private static Workspace toDto(WorkspaceView view) {
        return new Workspace(view.id(), view.name(), WorkspaceRole.fromValue(view.role().name()),
                view.createdAt().atOffset(ZoneOffset.UTC));
    }
}
