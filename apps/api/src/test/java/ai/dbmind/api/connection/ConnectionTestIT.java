package ai.dbmind.api.connection;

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
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Tests connections against a real Postgres: the app database container stands in as a customer database. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, CapturedMailConfiguration.class, SignedInUsers.class})
class ConnectionTestIT {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    SignedInUsers users;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    PostgreSQLContainer postgres;

    @Test
    void testingASavedConnectionRecordsWhatTheServerIsAndAllows() {
        SignedIn ann = users.create("Ann");
        String workspace = workspaceOf(ann);
        String id = createConnection(ann, workspace, postgres.getPassword());

        MvcTestResult result = mvc.post().uri("/api/v1/workspaces/{w}/connections/{c}/test", workspace, id)
                .with(csrf()).cookie(ann.accessCookie()).exchange();

        assertThat(result).hasStatusOk().bodyJson().extractingPath("$.ok").isEqualTo(true);
        assertThat(result).bodyJson().extractingPath("$.serverVersion").asString().startsWith("17");
        assertThat(result).bodyJson().extractingPath("$.capabilities").asArray().contains("DISCOVER_SCHEMA");
        assertThat(result).bodyJson().extractingPath("$.warnings").asArray()
                .anySatisfy(warning -> assertThat(warning).asString().contains("superuser"));

        MvcTestResult saved = mvc.get().uri("/api/v1/workspaces/{w}/connections/{c}", workspace, id)
                .cookie(ann.accessCookie()).exchange();
        assertThat(saved).bodyJson().extractingPath("$.status").isEqualTo("CONNECTED");
        assertThat(saved).bodyJson().extractingPath("$.lastCheckedAt").isNotNull();
    }

    @Test
    void aRefusedConnectionIsAResultNotAnError() {
        SignedIn ann = users.create("Ann");
        String workspace = workspaceOf(ann);
        String id = createConnection(ann, workspace, "wrong-password-value");

        MvcTestResult result = mvc.post().uri("/api/v1/workspaces/{w}/connections/{c}/test", workspace, id)
                .with(csrf()).cookie(ann.accessCookie()).exchange();

        assertThat(result).hasStatusOk().bodyJson().extractingPath("$.ok").isEqualTo(false);
        assertThat(result).bodyJson().extractingPath("$.error").asString()
                .contains("authentication").doesNotContain("wrong-password-value");
        assertThat(mvc.get().uri("/api/v1/workspaces/{w}/connections/{c}", workspace, id).cookie(ann.accessCookie()))
                .bodyJson().extractingPath("$.status").isEqualTo("FAILED");
    }

    @Test
    void formSettingsCanBeTestedBeforeSavingAndReuseTheStoredPasswordForTheSameServer() {
        SignedIn ann = users.create("Ann");
        String workspace = workspaceOf(ann);

        assertThat(testSettings(ann, workspace, settings(postgres.getHost(), postgres.getPassword()), null))
                .hasStatusOk().bodyJson().extractingPath("$.ok").isEqualTo(true);

        String id = createConnection(ann, workspace, postgres.getPassword());
        assertThat(testSettings(ann, workspace, settings(postgres.getHost(), null), id))
                .as("same server: the stored password is used")
                .hasStatusOk().bodyJson().extractingPath("$.ok").isEqualTo(true);
        assertThat(testSettings(ann, workspace, settings("203.0.113.10", null), id))
                .as("another server: the stored password is never sent there")
                .hasStatus(422).bodyJson().extractingPath("$.code").isEqualTo("connection.secret_reentry_required");
    }

    @Test
    void cloudMetadataAndOtherReservedAddressesAreRefused() {
        SignedIn ann = users.create("Ann");
        String workspace = workspaceOf(ann);

        assertThat(testSettings(ann, workspace, settings("169.254.169.254", "x"), null))
                .hasStatus(422).bodyJson().extractingPath("$.code").isEqualTo("connection.host_not_allowed");
    }

    @Test
    void savingAConnectionPointedElsewhereNeedsThePasswordAgain() {
        SignedIn ann = users.create("Ann");
        String workspace = workspaceOf(ann);
        String id = createConnection(ann, workspace, postgres.getPassword());

        MvcTestResult moved = mvc.put().uri("/api/v1/workspaces/{w}/connections/{c}", workspace, id).with(csrf())
                .cookie(ann.accessCookie()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Test DB\",\"environment\":\"TEST\",\"settings\":%s}"
                        .formatted(settings("evil.example.com", null)))
                .exchange();

        assertThat(moved).hasStatus(422)
                .bodyJson().extractingPath("$.code").isEqualTo("connection.secret_reentry_required");
    }

    @Test
    void viewersCannotTestUnsavedSettings() {
        SignedIn ann = users.create("Ann");
        SignedIn vic = users.create("Vic");
        String workspace = workspaceOf(ann);
        jdbc.sql("INSERT INTO workspace_members (workspace_id, user_id, role) VALUES (?, ?, 'VIEWER')")
                .params(UUID.fromString(workspace), vic.id()).update();

        assertThat(testSettings(vic, workspace, settings(postgres.getHost(), postgres.getPassword()), null))
                .hasStatus(403);
    }

    private MvcTestResult testSettings(SignedIn user, String workspace, String settings, String connectionId) {
        String body = connectionId == null
                ? "{\"settings\":%s}".formatted(settings)
                : "{\"settings\":%s,\"connectionId\":\"%s\"}".formatted(settings, connectionId);
        return mvc.post().uri("/api/v1/workspaces/{w}/connections/test", workspace).with(csrf())
                .cookie(user.accessCookie()).contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    private String createConnection(SignedIn user, String workspace, String password) {
        MvcTestResult created = mvc.post().uri("/api/v1/workspaces/{w}/connections", workspace).with(csrf())
                .cookie(user.accessCookie()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"DB %s\",\"environment\":\"TEST\",\"settings\":%s}"
                        .formatted(UUID.randomUUID(), settings(postgres.getHost(), password)))
                .exchange();
        assertThat(created).hasStatus(201);
        return JsonPath.read(body(created), "$.id");
    }

    private String settings(String host, String password) {
        String secret = password == null ? "" : ",\"password\":\"%s\"".formatted(password);
        return """
                {"type":"POSTGRESQL","host":"%s","port":%d,"databaseName":"%s","username":"%s","tls":false%s}"""
                .formatted(host, postgres.getFirstMappedPort(), postgres.getDatabaseName(), postgres.getUsername(),
                        secret);
    }

    private String workspaceOf(SignedIn user) {
        MvcTestResult created = mvc.post().uri("/api/v1/workspaces").with(csrf()).cookie(user.accessCookie())
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"WS %s\"}".formatted(UUID.randomUUID()))
                .exchange();
        return JsonPath.read(body(created), "$.id");
    }

    private static String body(MvcTestResult result) {
        try {
            return result.getResponse().getContentAsString();
        } catch (java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
