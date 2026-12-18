package ai.dbmind.api.overview;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import ai.dbmind.api.CapturedMailConfiguration;
import ai.dbmind.api.SignedInUsers;
import ai.dbmind.api.SignedInUsers.SignedIn;
import ai.dbmind.api.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Reads statistics seeded the way the collector stores them. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, CapturedMailConfiguration.class, SignedInUsers.class})
class OverviewApiIT {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    SignedInUsers users;

    @Autowired
    JdbcClient jdbc;

    private SignedIn ann;
    private String workspace;
    private String connection;

    @BeforeEach
    void connection() {
        ann = users.create("Ann");
        workspace = id(mvc.post().uri("/api/v1/workspaces").with(csrf()).cookie(ann.accessCookie())
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"WS %s\"}".formatted(UUID.randomUUID()))
                .exchange());
        connection = id(mvc.post().uri("/api/v1/workspaces/{w}/connections", workspace).with(csrf())
                .cookie(ann.accessCookie()).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Shop","environment":"TEST","settings":{"type":"MONGODB",
                         "connectionString":"mongodb://reader:pw@db.internal:27017","databaseName":"shop"}}""")
                .exchange());
    }

    @Test
    void beforeAnyReadingEveryMetricIsListedAsNotCollectedYet() {
        assertThat(overview()).hasStatusOk().bodyJson()
                .doesNotHavePath("$.collectedAt")
                .hasPathSatisfying("$.metrics[*].key", keys -> assertThat(keys).asArray().containsExactly(
                        "DATABASE_SIZE", "INDEX_SIZE", "INDEX_COUNT", "ESTIMATED_ROWS", "CONNECTIONS",
                        "CACHE_HIT_RATIO", "UPTIME"))
                .hasPathSatisfying("$.metrics[*].status",
                        s -> assertThat(s).asArray().containsOnly("UNAVAILABLE"))
                // never a zero standing in for "unknown"
                .hasPathSatisfying("$.metrics[*].value", v -> assertThat(v).asArray().isEmpty());
        assertThat(JsonPath.<String>read(body(overview()), "$.metrics[0].reason")).contains("none has finished yet");
    }

    @Test
    void showsTheLatestReadingWithUnitsStatusesAndReasons() {
        reading("now() - interval '1 day'", "DATABASE_SIZE", "AVAILABLE", 1.0, null);
        UUID latest = reading("now()", "DATABASE_SIZE", "AVAILABLE", 52_428_800.0, null);
        value(latest, "CONNECTIONS", "UNAVAILABLE", null, "Grant the clusterMonitor role.");
        value(latest, "CACHE_HIT_RATIO", "NOT_SUPPORTED", null, "WiredTiger only.");
        value(latest, "SOMETHING_NEWER", "AVAILABLE", 3.0, null); // written by a newer collector: ignored

        MvcTestResult result = overview();
        assertThat(result).hasStatusOk().bodyJson()
                .hasPathSatisfying("$.collectedAt", at -> assertThat(at).isNotNull())
                .hasPathSatisfying("$.metrics.length()", n -> assertThat(n).isEqualTo(7));
        String body = body(result);
        assertThat(JsonPath.<Double>read(body, "$.metrics[0].value")).isEqualTo(52_428_800.0);
        assertThat(JsonPath.<String>read(body, "$.metrics[0].unit")).isEqualTo("BYTES");
        assertThat(body).doesNotContain("\"reason\":null");
        assertThat(JsonPath.<String>read(body, "$.metrics[4].reason")).isEqualTo("Grant the clusterMonitor role.");
        assertThat(JsonPath.<String>read(body, "$.metrics[5].status")).isEqualTo("NOT_SUPPORTED");
        assertThat(JsonPath.<String>read(body, "$.metrics[5].unit")).isEqualTo("RATIO");
        assertThat(JsonPath.<String>read(body, "$.metrics[6].reason")).as("missing from the reading")
                .contains("not collected");
    }

    @Test
    void overviewsAreInvisibleOutsideTheirWorkspace() {
        SignedIn mallory = users.create("Mallory");

        assertThat(mvc.get().uri("/api/v1/workspaces/{w}/connections/{c}/overview", workspace, connection)
                .cookie(mallory.accessCookie())).hasStatus(404);
        assertThat(mvc.get().uri("/api/v1/workspaces/{w}/connections/{c}/overview", workspace, UUID.randomUUID())
                .cookie(ann.accessCookie())).hasStatus(404)
                .bodyJson().extractingPath("$.code").isEqualTo("connection.not_found");
    }

    private UUID reading(String collectedAt, String metric, String status, Double value, String reason) {
        UUID id = UUID.randomUUID();
        jdbc.sql("INSERT INTO database_stats (id, connection_id, collected_at) VALUES (?, ?, " + collectedAt + ")")
                .params(id, UUID.fromString(connection)).update();
        value(id, metric, status, value, reason);
        return id;
    }

    private void value(UUID statsId, String metric, String status, Double value, String reason) {
        jdbc.sql("INSERT INTO database_stat_values (stats_id, metric, status, value, reason) VALUES (?, ?, ?, ?, ?)")
                .params(statsId, metric, status, value, reason).update();
    }

    private MvcTestResult overview() {
        return mvc.get().uri("/api/v1/workspaces/{w}/connections/{c}/overview", workspace, connection)
                .cookie(ann.accessCookie()).exchange();
    }

    private static String body(MvcTestResult result) {
        try {
            return result.getResponse().getContentAsString();
        } catch (java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String id(MvcTestResult result) {
        return JsonPath.read(body(result), "$.id");
    }
}
