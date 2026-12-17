package ai.dbmind.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ApiApplicationIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer PG = new PostgreSQLContainer("pgvector/pgvector:pg17");

    @Autowired
    MockMvcTester mvc;

    @Test
    void migrationsApplyAndMetaEndpointResponds() {
        assertThat(mvc.get().uri("/api/v1/meta"))
                .hasStatusOk()
                .bodyJson().extractingPath("$.supportedDatabases").asArray().contains("POSTGRESQL", "MONGODB");
    }

    @Test
    void healthIsUp() {
        assertThat(mvc.get().uri("/actuator/health")).hasStatusOk();
    }
}
