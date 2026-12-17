package ai.dbmind.api.connection;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import ai.dbmind.api.CapturedMailConfiguration;
import ai.dbmind.api.SignedInUsers;
import ai.dbmind.api.SignedInUsers.SignedIn;
import ai.dbmind.api.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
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
class ConnectionApiIT {

    private static final String PASSWORD = "pg-s3cret-value";
    private static final String MONGO_URI = "mongodb+srv://reader:mongo-s3cret@cluster0.abc.mongodb.net/?retryWrites=true";

    @Autowired
    MockMvcTester mvc;

    @Autowired
    SignedInUsers users;

    @Autowired
    JdbcClient jdbc;

    @Test
    void adminAddsListsEditsAndDeletesConnections() {
        SignedIn ann = users.create("Ann");
        String workspace = workspaceOf(ann);

        MvcTestResult created = post(ann, workspace, postgres("Production DB", PASSWORD));
        assertThat(created).hasStatus(201);
        String id = read(created, "$.id");
        assertThat(created).bodyJson().extractingPath("$.status").isEqualTo("PENDING");
        assertThat(created).bodyJson().extractingPath("$.endpoint.hosts").isEqualTo("db.internal:5432");
        assertThat(post(ann, workspace, mongo("Events", MONGO_URI))).hasStatus(201)
                .bodyJson().extractingPath("$.endpoint.hosts").isEqualTo("cluster0.abc.mongodb.net");

        MvcTestResult list = mvc.get().uri("/api/v1/workspaces/{w}/connections", workspace)
                .cookie(ann.accessCookie()).exchange();
        assertThat(list).hasStatusOk().bodyJson().extractingPath("$.items[*].name").asArray()
                .containsExactly("Events", "Production DB");

        MvcTestResult renamed = put(ann, workspace, id, postgres("Primary", null));
        assertThat(renamed).hasStatusOk().bodyJson().extractingPath("$.name").isEqualTo("Primary");

        assertThat(mvc.delete().uri("/api/v1/workspaces/{w}/connections/{c}", workspace, id).with(csrf())
                .cookie(ann.accessCookie())).hasStatus(204);
        assertThat(mvc.get().uri("/api/v1/workspaces/{w}/connections/{c}", workspace, id)
                .cookie(ann.accessCookie())).hasStatus(404)
                .bodyJson().extractingPath("$.code").isEqualTo("connection.not_found");
    }

    @Test
    void secretsAreNeverReturnedStoredInPlainTextOrAudited() {
        SignedIn ann = users.create("Ann");
        String workspace = workspaceOf(ann);
        MvcTestResult pg = post(ann, workspace, postgres("Production DB", PASSWORD));
        MvcTestResult mg = post(ann, workspace, mongo("Events", MONGO_URI));
        String list = body(mvc.get().uri("/api/v1/workspaces/{w}/connections", workspace)
                .cookie(ann.accessCookie()).exchange());

        for (String response : new String[] {body(pg), body(mg), list}) {
            assertThat(response).doesNotContain(PASSWORD).doesNotContain("mongo-s3cret").doesNotContain("password");
        }
        byte[] stored = jdbc.sql("SELECT credentials_encrypted FROM db_connections WHERE id = ?")
                .param(UUID.fromString(read(pg, "$.id"))).query(byte[].class).single();
        assertThat(new String(stored, StandardCharsets.ISO_8859_1)).doesNotContain(PASSWORD);
        assertThat(jdbc.sql("SELECT metadata::text FROM audit_log WHERE workspace_id = ?")
                .param(UUID.fromString(workspace)).query(String.class).list())
                .isNotEmpty().allSatisfy(metadata -> assertThat(metadata).doesNotContain("s3cret"));
    }

    @Test
    void anOmittedSecretKeepsTheCurrentOneAndANewOneReplacesIt() {
        SignedIn ann = users.create("Ann");
        String workspace = workspaceOf(ann);
        String id = read(post(ann, workspace, postgres("Production DB", PASSWORD)), "$.id");
        byte[] original = secretOf(id);

        put(ann, workspace, id, postgres("Production DB", null));
        assertThat(secretOf(id)).isEqualTo(original);

        put(ann, workspace, id, postgres("Production DB", "rotated-password"));
        assertThat(secretOf(id)).isNotEqualTo(original);
    }

    @Test
    void viewersMaySeeButNotChangeConnections() {
        SignedIn ann = users.create("Ann");
        SignedIn vic = users.create("Vic");
        String workspace = workspaceOf(ann);
        String id = read(post(ann, workspace, postgres("Production DB", PASSWORD)), "$.id");
        jdbc.sql("INSERT INTO workspace_members (workspace_id, user_id, role) VALUES (?, ?, 'VIEWER')")
                .params(UUID.fromString(workspace), vic.id()).update();

        assertThat(mvc.get().uri("/api/v1/workspaces/{w}/connections/{c}", workspace, id).cookie(vic.accessCookie()))
                .hasStatusOk();
        assertThat(post(vic, workspace, postgres("Mine", PASSWORD))).hasStatus(403)
                .bodyJson().extractingPath("$.code").isEqualTo("workspace.forbidden");
        assertThat(mvc.delete().uri("/api/v1/workspaces/{w}/connections/{c}", workspace, id).with(csrf())
                .cookie(vic.accessCookie())).hasStatus(403);
    }

    @Test
    void connectionsAreInvisibleOutsideTheirWorkspace() {
        SignedIn ann = users.create("Ann");
        SignedIn mallory = users.create("Mallory");
        String annWorkspace = workspaceOf(ann);
        String malloryWorkspace = workspaceOf(mallory);
        String id = read(post(ann, annWorkspace, postgres("Production DB", PASSWORD)), "$.id");

        // Another user's workspace: not found.
        assertThat(mvc.get().uri("/api/v1/workspaces/{w}/connections", annWorkspace)
                .cookie(mallory.accessCookie())).hasStatus(404);
        // Ann's connection id under Mallory's own workspace: not found either.
        assertThat(mvc.get().uri("/api/v1/workspaces/{w}/connections/{c}", malloryWorkspace, id)
                .cookie(mallory.accessCookie())).hasStatus(404)
                .bodyJson().extractingPath("$.code").isEqualTo("connection.not_found");
        assertThat(put(mallory, malloryWorkspace, id, postgres("Stolen", null))).hasStatus(404);
    }

    @Test
    void invalidInputIsRejectedWithReasons() {
        SignedIn ann = users.create("Ann");
        String workspace = workspaceOf(ann);
        post(ann, workspace, postgres("Production DB", PASSWORD));

        assertThat(post(ann, workspace, postgres("production db", PASSWORD))).hasStatus(409)
                .bodyJson().extractingPath("$.code").isEqualTo("connection.name_taken");
        assertThat(post(ann, workspace, postgres("No password", null))).hasStatus(422)
                .bodyJson().extractingPath("$.code").isEqualTo("connection.secret_required");
        assertThat(post(ann, workspace, mongo("Bad", "http://example.com"))).hasStatus(422)
                .bodyJson().extractingPath("$.code").isEqualTo("connection.invalid_connection_string");
        assertThat(post(ann, workspace, """
                {"name":"x","environment":"PRODUCTION","settings":{"type":"POSTGRESQL","host":"","port":70000,
                 "databaseName":"shop","username":"reader","password":"p"}}"""))
                .hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("validation.failed");
        String id = read(post(ann, workspace, postgres("Typed", PASSWORD)), "$.id");
        assertThat(put(ann, workspace, id, mongo("Typed", MONGO_URI))).hasStatus(422)
                .bodyJson().extractingPath("$.code").isEqualTo("connection.type_immutable");
    }

    private String workspaceOf(SignedIn user) {
        MvcTestResult created = mvc.post().uri("/api/v1/workspaces").with(csrf()).cookie(user.accessCookie())
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"WS %s\"}".formatted(UUID.randomUUID()))
                .exchange();
        return read(created, "$.id");
    }

    private MvcTestResult post(SignedIn user, String workspace, String json) {
        return mvc.post().uri("/api/v1/workspaces/{w}/connections", workspace).with(csrf())
                .cookie(user.accessCookie()).contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private MvcTestResult put(SignedIn user, String workspace, String id, String json) {
        return mvc.put().uri("/api/v1/workspaces/{w}/connections/{c}", workspace, id).with(csrf())
                .cookie(user.accessCookie()).contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private byte[] secretOf(String id) {
        return jdbc.sql("SELECT credentials_encrypted FROM db_connections WHERE id = ?")
                .param(UUID.fromString(id)).query(byte[].class).single();
    }

    private static String postgres(String name, String password) {
        String secret = password == null ? "" : ",\"password\":\"%s\"".formatted(password);
        return """
                {"name":"%s","environment":"PRODUCTION","tags":["core"],"settings":{"type":"POSTGRESQL",
                 "host":"db.internal","port":5432,"databaseName":"shop","username":"reader"%s}}"""
                .formatted(name, secret);
    }

    private static String mongo(String name, String uri) {
        return """
                {"name":"%s","environment":"STAGING","settings":{"type":"MONGODB","connectionString":"%s",
                 "databaseName":"events"}}""".formatted(name, uri);
    }

    private static String body(MvcTestResult result) {
        try {
            return result.getResponse().getContentAsString();
        } catch (java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String read(MvcTestResult result, String path) {
        return JsonPath.read(body(result), path);
    }
}
