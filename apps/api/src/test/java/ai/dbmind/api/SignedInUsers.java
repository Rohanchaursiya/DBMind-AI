package ai.dbmind.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import ai.dbmind.api.identity.application.RegisterUser;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * Creates confirmed users and signs them in, for integration tests of authenticated endpoints.
 * Not a component: add it with {@code @Import(SignedInUsers.class)} next to {@code @AutoConfigureMockMvc}.
 */
public class SignedInUsers {

    private static final String PASSWORD = "correct horse battery";

    private final RegisterUser registerUser;
    private final JdbcClient jdbc;
    private final MockMvcTester mvc;

    public SignedInUsers(RegisterUser registerUser, JdbcClient jdbc, MockMvcTester mvc) {
        this.registerUser = registerUser;
        this.jdbc = jdbc;
        this.mvc = mvc;
    }

    /** A new confirmed user, signed in; use the returned cookie on requests. */
    public SignedIn create(String displayName) {
        String email = "user-" + UUID.randomUUID() + "@example.com";
        registerUser.handle(new RegisterUser.Command(email, displayName, PASSWORD));
        jdbc.sql("UPDATE users SET email_verified = true WHERE email = ?").param(email).update();
        UUID id = jdbc.sql("SELECT id FROM users WHERE email = ?").param(email).query(UUID.class).single();

        MvcTestResult login = mvc.post().uri("/api/v1/auth/login").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD))
                .exchange();
        assertThat(login).hasStatusOk();
        return new SignedIn(id, email, login.getResponse().getCookie("dbmind_access"));
    }

    public record SignedIn(UUID id, String email, Cookie accessCookie) {}
}
