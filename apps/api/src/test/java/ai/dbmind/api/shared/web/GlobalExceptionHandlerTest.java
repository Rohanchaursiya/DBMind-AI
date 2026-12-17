package ai.dbmind.api.shared.web;

import static org.assertj.core.api.Assertions.assertThat;

import ai.dbmind.api.shared.error.ConflictException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Exercises the handler through real Spring MVC dispatching, without starting the application. */
class GlobalExceptionHandlerTest {

    private final MockMvcTester mvc = MockMvcTester.create(
            MockMvcBuilders.standaloneSetup(new FailingController())
                    .setControllerAdvice(new GlobalExceptionHandler())
                    .build());

    @Test
    void domainExceptionBecomesProblemWithCodeAndMappedStatus() {
        assertThat(mvc.get().uri("/conflict"))
                .hasStatus(409)
                .hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson()
                .hasPathSatisfying("$.code", code -> assertThat(code).asString().isEqualTo("thing.name_taken"))
                .hasPathSatisfying("$.type", type -> assertThat(type).asString()
                        .isEqualTo("urn:dbmind:problem:thing.name_taken"))
                .hasPathSatisfying("$.detail", detail -> assertThat(detail).asString().isEqualTo("Name taken."));
    }

    @Test
    void beanValidationListsFieldErrors() {
        assertThat(mvc.post().uri("/things").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .hasStatus(400)
                .bodyJson()
                .hasPathSatisfying("$.code", code -> assertThat(code).asString().isEqualTo("validation.failed"))
                .hasPathSatisfying("$.errors[0].field", field -> assertThat(field).asString().isEqualTo("name"));
    }

    @Test
    void frameworkErrorsGetARequestCode() {
        assertThat(mvc.post().uri("/things").contentType(MediaType.APPLICATION_JSON).content("not json"))
                .hasStatus(400)
                .bodyJson().extractingPath("$.code").isEqualTo("request.bad_request");
    }

    @Test
    void accessDeniedBecomesForbidden() {
        assertThat(mvc.get().uri("/forbidden"))
                .hasStatus(403)
                .bodyJson().extractingPath("$.code").isEqualTo("auth.forbidden");
    }

    @Test
    void unexpectedErrorsDoNotLeakDetails() {
        assertThat(mvc.get().uri("/boom"))
                .hasStatus(500)
                .bodyJson()
                .hasPathSatisfying("$.code", code -> assertThat(code).asString().isEqualTo("internal.error"))
                .hasPathSatisfying("$.detail", detail -> assertThat(detail).asString().doesNotContain("db-password"));
    }

    @RestController
    static class FailingController {

        record NewThing(@NotBlank String name) {}

        @GetMapping("/conflict")
        void conflict() {
            throw new ConflictException("thing.name_taken", "Name taken.");
        }

        @PostMapping("/things")
        void create(@Valid @RequestBody NewThing thing) {}

        @GetMapping("/forbidden")
        void forbidden() {
            throw new AccessDeniedException("no");
        }

        @GetMapping("/boom")
        void boom() {
            throw new IllegalStateException("connection to db-password=hunter2 failed");
        }
    }
}
