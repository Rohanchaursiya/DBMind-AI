package ai.dbmind.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ApiSecurityIT {

    @Autowired
    MockMvcTester mvc;

    @Test
    void metaIsPublicAndServedFromTheContract() {
        assertThat(mvc.get().uri("/api/v1/meta"))
                .hasStatusOk()
                .bodyJson().extractingPath("$.supportedDatabases").asArray().contains("POSTGRESQL", "MONGODB");
    }

    @Test
    void contractIsPublished() {
        assertThat(mvc.get().uri("/api/openapi.yaml"))
                .hasStatusOk()
                .bodyText().contains("operationId: getMeta");
    }

    @Test
    void healthIsPublic() {
        assertThat(mvc.get().uri("/actuator/health")).hasStatusOk();
    }

    @Test
    void everythingElseRequiresAuthenticationAndAnswersWithAProblem() {
        assertThat(mvc.get().uri("/api/v1/workspaces"))
                .hasStatus(401)
                .hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson().extractingPath("$.code").isEqualTo("auth.unauthenticated");
    }

    @Test
    void metricsAreNotPublic() {
        assertThat(mvc.get().uri("/actuator/prometheus")).hasStatus(401);
    }
}
