package ai.dbmind.api.identity;

import static org.assertj.core.api.Assertions.assertThat;

import ai.dbmind.api.CapturedMailConfiguration;
import ai.dbmind.api.TestcontainersConfiguration;
import ai.dbmind.api.identity.application.RegisterUser;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.TestPropertySource;

/**
 * Talks to a real HTTP server with a cookie jar, the way a browser does: get the CSRF cookie,
 * echo it in a header, sign in, use the session, refresh, sign out.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import({TestcontainersConfiguration.class, CapturedMailConfiguration.class})
@TestPropertySource(properties = "dbmind.auth.cookie-secure=false") // plain HTTP in this test
class BrowserSessionIT {

    @LocalServerPort
    int port;

    @Autowired
    RegisterUser registerUser;

    @Autowired
    JdbcClient jdbc;

    private final CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
    private final HttpClient http = HttpClient.newBuilder().cookieHandler(cookies).build();

    @Test
    void fullBrowserSession() throws Exception {
        String email = "browser-" + UUID.randomUUID() + "@example.com";
        registerUser.handle(new RegisterUser.Command(email, "Ann", "correct horse battery"));
        jdbc.sql("UPDATE users SET email_verified = true WHERE email = ?").param(email).update();

        assertThat(get("/api/v1/meta").statusCode()).isEqualTo(200);
        assertThat(cookie("XSRF-TOKEN")).as("CSRF cookie after first request").isNotNull();

        HttpResponse<String> withoutHeader = post("/api/v1/auth/login", loginBody(email), false);
        assertThat(withoutHeader.statusCode()).isEqualTo(403);

        HttpResponse<String> login = post("/api/v1/auth/login", loginBody(email), true);
        assertThat(login.statusCode()).isEqualTo(200);
        assertThat(cookie("dbmind_access")).isNotNull();

        assertThat(get("/api/v1/me").body()).contains(email);

        // Authenticated requests must not reset the CSRF token: a token read by the page stays valid
        // while other requests run (a reset made concurrent writes, e.g. signing out, fail at random).
        String token = cookie("XSRF-TOKEN").getValue();
        for (int i = 0; i < 3; i++) {
            HttpResponse<String> response = get("/api/v1/workspaces");
            assertThat(response.headers().allValues("Set-Cookie")).noneMatch(c -> c.startsWith("XSRF-TOKEN="));
        }
        assertThat(cookie("XSRF-TOKEN").getValue()).isEqualTo(token);

        assertThat(post("/api/v1/auth/refresh", "", true).statusCode()).isEqualTo(204);
        assertThat(get("/api/v1/me").statusCode()).isEqualTo(200);

        assertThat(post("/api/v1/auth/logout", "", true).statusCode()).isEqualTo(204);
        assertThat(get("/api/v1/me").statusCode()).isEqualTo(401);
    }

    private HttpResponse<String> get(String path) throws Exception {
        return http.send(HttpRequest.newBuilder(uri(path)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String json, boolean withCsrfHeader) throws Exception {
        var request = HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json));
        if (withCsrfHeader) {
            request.header("X-XSRF-TOKEN", cookie("XSRF-TOKEN").getValue());
        }
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpCookie cookie(String name) {
        return cookies.getCookieStore().getCookies().stream()
                .filter(cookie -> cookie.getName().equals(name) && !cookie.getValue().isEmpty())
                .findFirst()
                .orElse(null);
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private static String loginBody(String email) {
        return """
                {"email":"%s","password":"correct horse battery"}""".formatted(email);
    }
}
