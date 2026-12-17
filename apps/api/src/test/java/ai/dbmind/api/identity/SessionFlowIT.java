package ai.dbmind.api.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import ai.dbmind.api.CapturedMailConfiguration;
import ai.dbmind.api.TestcontainersConfiguration;
import ai.dbmind.api.identity.application.RegisterUser;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, CapturedMailConfiguration.class})
class SessionFlowIT {

    private static final String PASSWORD = "correct horse battery";

    @Autowired
    MockMvcTester mvc;

    @Autowired
    RegisterUser registerUser;

    @Autowired
    JdbcClient jdbc;

    @Test
    void loginSetsHttpOnlyCookiesAndOpensTheAccount() {
        String email = verifiedUser();

        MvcTestResult login = login(email, PASSWORD);

        assertThat(login).hasStatusOk().bodyJson().extractingPath("$.email").isEqualTo(email);
        List<String> setCookies = login.getResponse().getHeaders(HttpHeaders.SET_COOKIE);
        assertThat(setCookies).anySatisfy(c -> assertThat(c)
                .startsWith("dbmind_access=").contains("HttpOnly", "Path=/api", "SameSite=Lax"));
        assertThat(setCookies).anySatisfy(c -> assertThat(c)
                .startsWith("dbmind_refresh=").contains("HttpOnly", "Path=/api/v1/auth", "SameSite=Strict"));

        assertThat(mvc.get().uri("/api/v1/me").cookie(cookie(login, "dbmind_access")))
                .hasStatusOk()
                .bodyJson().extractingPath("$.displayName").isEqualTo("Ann");
    }

    @Test
    void meRequiresASession() {
        assertThat(mvc.get().uri("/api/v1/me")).hasStatus(401)
                .bodyJson().extractingPath("$.code").isEqualTo("auth.unauthenticated");
        assertThat(mvc.get().uri("/api/v1/me").cookie(new Cookie("dbmind_access", "garbage"))).hasStatus(401)
                .bodyJson().extractingPath("$.code").isEqualTo("auth.unauthenticated");
    }

    @Test
    void refreshRotatesAndReuseEndsTheSession() {
        MvcTestResult login = login(verifiedUser(), PASSWORD);
        Cookie firstRefresh = cookie(login, "dbmind_refresh");

        MvcTestResult refreshed = mvc.post().uri("/api/v1/auth/refresh").with(csrf())
                // A stale access cookie must not block the refresh endpoint.
                .cookie(firstRefresh, new Cookie("dbmind_access", "expired-or-garbage"))
                .exchange();
        assertThat(refreshed).hasStatus(204);
        Cookie secondRefresh = cookie(refreshed, "dbmind_refresh");
        assertThat(secondRefresh.getValue()).isNotEqualTo(firstRefresh.getValue());
        assertThat(mvc.get().uri("/api/v1/me").cookie(cookie(refreshed, "dbmind_access"))).hasStatusOk();

        // Replaying the first token looks like theft: both tokens stop working.
        assertThat(mvc.post().uri("/api/v1/auth/refresh").with(csrf()).cookie(firstRefresh))
                .hasStatus(401)
                .bodyJson().extractingPath("$.code").isEqualTo("auth.session_expired");
        assertThat(mvc.post().uri("/api/v1/auth/refresh").with(csrf()).cookie(secondRefresh)).hasStatus(401);
    }

    @Test
    void logoutClearsCookiesAndRevokesTheSession() {
        MvcTestResult login = login(verifiedUser(), PASSWORD);
        Cookie refresh = cookie(login, "dbmind_refresh");

        MvcTestResult logout = mvc.post().uri("/api/v1/auth/logout").with(csrf()).cookie(refresh).exchange();

        assertThat(logout).hasStatus(204);
        assertThat(logout.getResponse().getHeaders(HttpHeaders.SET_COOKIE))
                .anySatisfy(c -> assertThat(c).startsWith("dbmind_access=;").contains("Max-Age=0"))
                .anySatisfy(c -> assertThat(c).startsWith("dbmind_refresh=;").contains("Max-Age=0"));
        assertThat(mvc.post().uri("/api/v1/auth/refresh").with(csrf()).cookie(refresh)).hasStatus(401);
    }

    @Test
    void wrongPasswordAndUnverifiedAccountsAreRefused() {
        String email = verifiedUser();
        assertThat(login(email, "not the password")).hasStatus(401)
                .bodyJson().extractingPath("$.code").isEqualTo("auth.invalid_credentials");

        String unverified = registeredUser();
        assertThat(login(unverified, PASSWORD)).hasStatus(403)
                .bodyJson().extractingPath("$.code").isEqualTo("auth.email_not_verified");
    }

    @Test
    void repeatedFailuresAreRateLimited() {
        String email = verifiedUser();
        for (int i = 0; i < 10; i++) {
            assertThat(login(email, "wrong password " + i)).hasStatus(401);
        }
        assertThat(login(email, PASSWORD)).hasStatus(429)
                .bodyJson().extractingPath("$.code").isEqualTo("auth.too_many_attempts");
    }

    @Test
    void stateChangingRequestsNeedTheCsrfToken() {
        assertThat(mvc.post().uri("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(loginBody(verifiedUser(), PASSWORD)))
                .hasStatus(403)
                .bodyJson().extractingPath("$.code").isEqualTo("auth.csrf_invalid");
    }

    private MvcTestResult login(String email, String password) {
        return mvc.post().uri("/api/v1/auth/login").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginBody(email, password))
                .exchange();
    }

    private static String loginBody(String email, String password) {
        return """
                {"email":"%s","password":"%s"}""".formatted(email, password);
    }

    private String registeredUser() {
        String email = "user-" + UUID.randomUUID() + "@example.com";
        registerUser.handle(new RegisterUser.Command(email, "Ann", PASSWORD));
        return email;
    }

    private String verifiedUser() {
        String email = registeredUser();
        jdbc.sql("UPDATE users SET email_verified = true WHERE email = ?").param(email).update();
        return email;
    }

    private static Cookie cookie(MvcTestResult result, String name) {
        Cookie cookie = result.getResponse().getCookie(name);
        assertThat(cookie).as("cookie " + name).isNotNull();
        return cookie;
    }
}
