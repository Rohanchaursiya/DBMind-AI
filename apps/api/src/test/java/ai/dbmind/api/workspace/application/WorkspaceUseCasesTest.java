package ai.dbmind.api.workspace.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.dbmind.api.shared.audit.AuditEvent;
import ai.dbmind.api.shared.audit.AuditTrail;
import ai.dbmind.api.shared.id.UuidV7Generator;
import ai.dbmind.api.shared.security.CurrentUser;
import ai.dbmind.api.workspace.api.WorkspaceRole;
import ai.dbmind.api.workspace.domain.InsufficientWorkspaceRoleException;
import ai.dbmind.api.workspace.domain.Organization;
import ai.dbmind.api.workspace.domain.Workspace;
import ai.dbmind.api.workspace.domain.WorkspaceName;
import ai.dbmind.api.workspace.domain.WorkspaceNameTakenException;
import ai.dbmind.api.workspace.domain.WorkspaceNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WorkspaceUseCasesTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-17T10:00:00Z"), ZoneOffset.UTC);
    private final InMemoryWorkspaces workspaces = new InMemoryWorkspaces();
    private final InMemoryOrganizations organizations = new InMemoryOrganizations();
    private final List<AuditEvent> audit = new ArrayList<>();
    private final AuditTrail auditTrail = audit::add;
    private final SwitchableUser currentUser = new SwitchableUser();
    private final WorkspaceAccessService access = new WorkspaceAccessService(workspaces, currentUser);

    private final CreateWorkspace create = new CreateWorkspace(workspaces, organizations, currentUser,
            new UuidV7Generator(clock), clock, auditTrail);
    private final ListMyWorkspaces list = new ListMyWorkspaces(workspaces, currentUser);
    private final GetWorkspace get = new GetWorkspace(workspaces, access);
    private final RenameWorkspace rename = new RenameWorkspace(workspaces, access, currentUser, auditTrail);
    private final DeleteWorkspace delete = new DeleteWorkspace(workspaces, access, currentUser, auditTrail);

    private final UUID ann = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    @Test
    void creatorBecomesOwnerAndWorkspacesShareTheirOrganization() {
        currentUser.id = ann;

        WorkspaceView first = create.handle("Payments");
        WorkspaceView second = create.handle("Analytics");

        assertThat(first.role()).isEqualTo(WorkspaceRole.OWNER);
        assertThat(organizations.byId).hasSize(1);
        assertThat(list.handle()).extracting(WorkspaceView::name).containsExactly("Payments", "Analytics");
        assertThat(workspaces.findById(second.id()).orElseThrow().organizationId())
                .isEqualTo(workspaces.findById(first.id()).orElseThrow().organizationId());
        assertThat(audit).extracting(AuditEvent::action).containsOnly("workspace.created");
    }

    @Test
    void namesAreUniqueWithinAnOrganizationIgnoringCase() {
        currentUser.id = ann;
        create.handle("Payments");

        assertThatThrownBy(() -> create.handle("payments")).isInstanceOf(WorkspaceNameTakenException.class);

        currentUser.id = bob;
        assertThat(create.handle("Payments").name()).isEqualTo("Payments"); // another organization
    }

    @Test
    void nonMembersCannotTellAWorkspaceExists() {
        currentUser.id = ann;
        UUID id = create.handle("Payments").id();

        currentUser.id = bob;
        assertThatThrownBy(() -> get.handle(id)).isInstanceOf(WorkspaceNotFoundException.class);
        assertThatThrownBy(() -> rename.handle(id, "Mine")).isInstanceOf(WorkspaceNotFoundException.class);
        assertThatThrownBy(() -> delete.handle(id)).isInstanceOf(WorkspaceNotFoundException.class);
        assertThat(list.handle()).isEmpty();
    }

    @Test
    void rolesLimitWhatMembersCanDo() {
        currentUser.id = ann;
        UUID id = create.handle("Payments").id();
        workspaces.addMember(id, bob, WorkspaceRole.ADMIN);

        currentUser.id = bob;
        assertThat(rename.handle(id, "Payments EU").name()).isEqualTo("Payments EU");
        assertThatThrownBy(() -> delete.handle(id)).isInstanceOf(InsufficientWorkspaceRoleException.class);

        currentUser.id = ann;
        delete.handle(id);
        assertThat(workspaces.findById(id)).isEmpty();
    }

    @Test
    void renamingToItsOwnNameIsAllowed() {
        currentUser.id = ann;
        UUID id = create.handle("Payments").id();

        assertThat(rename.handle(id, "PAYMENTS").name()).isEqualTo("PAYMENTS");
    }

    private static final class SwitchableUser extends CurrentUser {

        UUID id;

        @Override
        public Optional<UUID> findId() {
            return Optional.ofNullable(id);
        }
    }

    private static final class InMemoryOrganizations implements Organizations {

        final Map<UUID, Organization> byId = new HashMap<>();

        @Override
        public void add(Organization organization) {
            byId.put(organization.id(), organization);
        }

        @Override
        public Optional<Organization> findCreatedBy(UUID userId) {
            return byId.values().stream().filter(org -> userId.equals(org.createdBy())).findFirst();
        }
    }

    private static final class InMemoryWorkspaces implements Workspaces {

        final Map<UUID, Workspace> byId = new java.util.LinkedHashMap<>();
        final Map<UUID, Map<UUID, WorkspaceRole>> members = new HashMap<>();

        @Override
        public void add(Workspace workspace) {
            byId.put(workspace.id(), workspace);
        }

        @Override
        public void update(Workspace workspace) {
            byId.put(workspace.id(), workspace);
        }

        @Override
        public void delete(UUID workspaceId) {
            byId.remove(workspaceId);
            members.remove(workspaceId);
        }

        @Override
        public Optional<Workspace> findById(UUID workspaceId) {
            return Optional.ofNullable(byId.get(workspaceId));
        }

        @Override
        public boolean nameExists(UUID organizationId, WorkspaceName name, UUID excludingWorkspaceId) {
            return byId.values().stream().anyMatch(w -> w.organizationId().equals(organizationId)
                    && w.name().value().equalsIgnoreCase(name.value()) && !w.id().equals(excludingWorkspaceId));
        }

        @Override
        public void addMember(UUID workspaceId, UUID userId, WorkspaceRole role) {
            members.computeIfAbsent(workspaceId, k -> new HashMap<>()).put(userId, role);
        }

        @Override
        public Optional<WorkspaceRole> roleOf(UUID workspaceId, UUID userId) {
            return Optional.ofNullable(members.getOrDefault(workspaceId, Map.of()).get(userId));
        }

        @Override
        public List<Membership> forUser(UUID userId) {
            return byId.values().stream()
                    .filter(w -> roleOf(w.id(), userId).isPresent())
                    .map(w -> new Membership(w, roleOf(w.id(), userId).orElseThrow()))
                    .toList();
        }
    }
}
