package ai.dbmind.api.discovery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import ai.dbmind.api.CapturedMailConfiguration;
import ai.dbmind.api.SignedInUsers;
import ai.dbmind.api.SignedInUsers.SignedIn;
import ai.dbmind.api.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.time.Duration;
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

/** The API side only: queuing and reporting runs. The collector, which executes them, is not running here. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, CapturedMailConfiguration.class, SignedInUsers.class})
class DiscoveryApiIT {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    SignedInUsers users;

    @Autowired
    JdbcClient jdbc;

    @Test
    void creatingAConnectionQueuesADiscoveryRun() {
        SignedIn ann = users.create("Ann");
        String workspace = workspaceOf(ann);
        String connection = connectionIn(ann, workspace);

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(runs(ann, workspace, connection))
                .bodyJson().extractingPath("$.items[0].trigger").isEqualTo("CONNECTION_CREATED"));
        assertThat(runs(ann, workspace, connection)).bodyJson().extractingPath("$.items[0].status").isEqualTo("QUEUED");
    }

    @Test
    void startingWhileARunIsActiveReturnsThatRun() {
        SignedIn ann = users.create("Ann");
        String workspace = workspaceOf(ann);
        String connection = connectionIn(ann, workspace);
        awaitRuns(connection, 1);

        MvcTestResult first = start(ann, workspace, connection);
        MvcTestResult second = start(ann, workspace, connection);

        assertThat(first).hasStatus(202);
        assertThat(id(second)).isEqualTo(id(first));
        assertThat(countRuns(connection)).isEqualTo(1);
    }

    @Test
    void aNewRunIsQueuedOnceThePreviousOneFinished() {
        SignedIn ann = users.create("Ann");
        String workspace = workspaceOf(ann);
        String connection = connectionIn(ann, workspace);
        awaitRuns(connection, 1);
        // What the collector does when it finishes:
        jdbc.sql("UPDATE discovery_runs SET status = 'SUCCEEDED', finished_at = now() WHERE connection_id = ?")
                .param(UUID.fromString(connection)).update();

        MvcTestResult started = start(ann, workspace, connection);

        assertThat(started).hasStatus(202).bodyJson().extractingPath("$.trigger").isEqualTo("MANUAL");
        assertThat(mvc.get().uri("/api/v1/workspaces/{w}/connections/{c}/discoveries/{r}", workspace, connection,
                id(started)).cookie(ann.accessCookie())).hasStatusOk()
                .bodyJson().extractingPath("$.status").isEqualTo("QUEUED");
        assertThat(runs(ann, workspace, connection)).bodyJson().extractingPath("$.items[*].trigger").asArray()
                .containsExactly("MANUAL", "CONNECTION_CREATED");
    }

    @Test
    void viewersSeeRunsButCannotStartThem() {
        SignedIn ann = users.create("Ann");
        SignedIn vic = users.create("Vic");
        String workspace = workspaceOf(ann);
        String connection = connectionIn(ann, workspace);
        jdbc.sql("INSERT INTO workspace_members (workspace_id, user_id, role) VALUES (?, ?, 'VIEWER')")
                .params(UUID.fromString(workspace), vic.id()).update();

        assertThat(runs(vic, workspace, connection)).hasStatusOk();
        assertThat(start(vic, workspace, connection)).hasStatus(403);
    }

    @Test
    void runsAreInvisibleOutsideTheirWorkspace() {
        SignedIn ann = users.create("Ann");
        SignedIn mallory = users.create("Mallory");
        String workspace = workspaceOf(ann);
        String connection = connectionIn(ann, workspace);
        String malloryWorkspace = workspaceOf(mallory);

        assertThat(runs(mallory, workspace, connection)).hasStatus(404);
        assertThat(start(mallory, malloryWorkspace, connection)).hasStatus(404)
                .bodyJson().extractingPath("$.code").isEqualTo("connection.not_found");
        assertThat(runs(mallory, malloryWorkspace, connection)).hasStatusOk()
                .bodyJson().extractingPath("$.items").asArray().isEmpty();
    }

    private MvcTestResult start(SignedIn user, String workspace, String connection) {
        return mvc.post().uri("/api/v1/workspaces/{w}/connections/{c}/discoveries", workspace, connection)
                .with(csrf()).cookie(user.accessCookie()).exchange();
    }

    private MvcTestResult runs(SignedIn user, String workspace, String connection) {
        return mvc.get().uri("/api/v1/workspaces/{w}/connections/{c}/discoveries", workspace, connection)
                .cookie(user.accessCookie()).exchange();
    }

    private void awaitRuns(String connection, int count) {
        await().atMost(Duration.ofSeconds(10)).until(() -> countRuns(connection) == count);
    }

    private long countRuns(String connection) {
        return jdbc.sql("SELECT count(*) FROM discovery_runs WHERE connection_id = ?")
                .param(UUID.fromString(connection)).query(Long.class).single();
    }

    private String connectionIn(SignedIn user, String workspace) {
        MvcTestResult created = mvc.post().uri("/api/v1/workspaces/{w}/connections", workspace).with(csrf())
                .cookie(user.accessCookie()).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Shop","environment":"TEST","settings":{"type":"POSTGRESQL","host":"db.internal",
                         "port":5432,"databaseName":"shop","username":"reader","password":"pw"}}""")
                .exchange();
        return id(created);
    }

    private String workspaceOf(SignedIn user) {
        return id(mvc.post().uri("/api/v1/workspaces").with(csrf()).cookie(user.accessCookie())
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"WS %s\"}".formatted(UUID.randomUUID()))
                .exchange());
    }

    private static String id(MvcTestResult result) {
        try {
            return JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        } catch (java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
