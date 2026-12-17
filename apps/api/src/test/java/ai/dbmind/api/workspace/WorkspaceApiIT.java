package ai.dbmind.api.workspace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import ai.dbmind.api.CapturedMailConfiguration;
import ai.dbmind.api.SignedInUsers;
import ai.dbmind.api.SignedInUsers.SignedIn;
import ai.dbmind.api.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, CapturedMailConfiguration.class, SignedInUsers.class})
class WorkspaceApiIT {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    SignedInUsers users;

    @Autowired
    JdbcClient jdbc;

    @Test
    void ownerCreatesListsRenamesAndDeletesAWorkspace() {
        SignedIn ann = users.create("Ann");

        MvcTestResult created = create(ann, "Payments");
        assertThat(created).hasStatus(201).hasHeader("Location", "/api/v1/workspaces/" + idOf(created));
        assertThat(created).bodyJson().extractingPath("$.role").isEqualTo("OWNER");
        String id = idOf(created);

        assertThat(mvc.get().uri("/api/v1/workspaces").cookie(ann.accessCookie()))
                .hasStatusOk().bodyJson().extractingPath("$.items[*].name").asArray().containsExactly("Payments");

        assertThat(mvc.patch().uri("/api/v1/workspaces/{id}", id).with(csrf()).cookie(ann.accessCookie())
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Payments EU\"}"))
                .hasStatusOk().bodyJson().extractingPath("$.name").isEqualTo("Payments EU");

        assertThat(mvc.delete().uri("/api/v1/workspaces/{id}", id).with(csrf()).cookie(ann.accessCookie()))
                .hasStatus(204);
        assertThat(mvc.get().uri("/api/v1/workspaces/{id}", id).cookie(ann.accessCookie())).hasStatus(404);
        assertThat(jdbc.sql("SELECT action FROM audit_log WHERE target_id = ? ORDER BY id").param(id)
                .query(String.class).list())
                .containsExactly("workspace.created", "workspace.renamed", "workspace.deleted");
    }

    @Test
    void otherUsersCannotSeeOrChangeAWorkspace() {
        SignedIn ann = users.create("Ann");
        SignedIn mallory = users.create("Mallory");
        String id = idOf(create(ann, "Payments"));

        assertThat(mvc.get().uri("/api/v1/workspaces/{id}", id).cookie(mallory.accessCookie()))
                .hasStatus(404).bodyJson().extractingPath("$.code").isEqualTo("workspace.not_found");
        assertThat(mvc.patch().uri("/api/v1/workspaces/{id}", id).with(csrf()).cookie(mallory.accessCookie())
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Mine\"}")).hasStatus(404);
        assertThat(mvc.delete().uri("/api/v1/workspaces/{id}", id).with(csrf()).cookie(mallory.accessCookie()))
                .hasStatus(404);
        assertThat(mvc.get().uri("/api/v1/workspaces").cookie(mallory.accessCookie()))
                .hasStatusOk().bodyJson().extractingPath("$.items").asArray().isEmpty();
        // An id that does not exist answers exactly the same as someone else's workspace.
        assertThat(mvc.get().uri("/api/v1/workspaces/{id}", UUID.randomUUID()).cookie(mallory.accessCookie()))
                .hasStatus(404).bodyJson().extractingPath("$.code").isEqualTo("workspace.not_found");
    }

    @Test
    void membersWithWeakerRolesAreForbiddenFromAdminActions() {
        SignedIn ann = users.create("Ann");
        SignedIn viewer = users.create("Vic");
        String id = idOf(create(ann, "Payments"));
        // Invitations arrive with Team & Access; add the membership directly for now.
        jdbc.sql("INSERT INTO workspace_members (workspace_id, user_id, role) VALUES (?, ?, 'VIEWER')")
                .params(UUID.fromString(id), viewer.id()).update();

        assertThat(mvc.get().uri("/api/v1/workspaces/{id}", id).cookie(viewer.accessCookie()))
                .hasStatusOk().bodyJson().extractingPath("$.role").isEqualTo("VIEWER");
        assertThat(mvc.patch().uri("/api/v1/workspaces/{id}", id).with(csrf()).cookie(viewer.accessCookie())
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Mine\"}"))
                .hasStatus(403).bodyJson().extractingPath("$.code").isEqualTo("workspace.forbidden");
    }

    @Test
    void duplicateAndInvalidNamesAreRejected() {
        SignedIn ann = users.create("Ann");
        create(ann, "Payments");

        assertThat(create(ann, "PAYMENTS")).hasStatus(409)
                .bodyJson().extractingPath("$.code").isEqualTo("workspace.name_taken");
        assertThat(create(ann, "")).hasStatus(400)
                .bodyJson().extractingPath("$.errors[0].field").isEqualTo("name");
    }

    @Test
    void workspacesRequireASession() {
        assertThat(mvc.get().uri("/api/v1/workspaces")).hasStatus(401);
    }

    private MvcTestResult create(SignedIn user, String name) {
        return mvc.post().uri("/api/v1/workspaces").with(csrf()).cookie(user.accessCookie())
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"%s\"}".formatted(name)).exchange();
    }

    private static String idOf(MvcTestResult result) {
        try {
            return JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        } catch (java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
