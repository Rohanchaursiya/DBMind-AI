package ai.dbmind.api.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import ai.dbmind.api.CapturedMailConfiguration;
import ai.dbmind.api.TestcontainersConfiguration;
import ai.dbmind.api.identity.application.RegisterUser;
import ai.dbmind.api.shared.mail.EmailMessage;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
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
@Import({TestcontainersConfiguration.class, CapturedMailConfiguration.class})
class PasswordResetFlowIT {

    private static final Pattern TOKEN = Pattern.compile("token=([A-Za-z0-9_-]+)");
    private static final String OLD = "the old passphrase";
    private static final String NEW = "a brand new passphrase";

    @Autowired
    MockMvcTester mvc;

    @Autowired
    RegisterUser registerUser;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    List<EmailMessage> outbox;

    @Test
    void resetThroughTheEmailLinkReplacesThePasswordAndEndsSessions() {
        String email = verifiedUser();
        Cookie refresh = login(email, OLD).getResponse().getCookie("dbmind_refresh");

        assertThat(post("/api/v1/auth/password/forgot", "{\"email\":\"%s\"}".formatted(email))).hasStatus(202);
        EmailMessage message = awaitEmail(email, "Reset your DBMind AI password");
        String token = tokenIn(message);

        assertThat(post("/api/v1/auth/password/reset", resetBody(token, NEW))).hasStatus(204);

        assertThat(login(email, OLD)).hasStatus(401);
        assertThat(login(email, NEW)).hasStatusOk();
        assertThat(mvc.post().uri("/api/v1/auth/refresh").with(csrf()).cookie(refresh))
                .as("sessions from before the reset are revoked").hasStatus(401);
        assertThat(post("/api/v1/auth/password/reset", resetBody(token, "yet another passphrase")))
                .hasStatus(422)
                .bodyJson().extractingPath("$.code").isEqualTo("auth.reset_token_invalid");
    }

    @Test
    void unknownEmailsAreAcceptedSilently() {
        assertThat(post("/api/v1/auth/password/forgot", "{\"email\":\"nobody-%s@example.com\"}"
                .formatted(UUID.randomUUID()))).hasStatus(202);
    }

    @Test
    void weakNewPasswordsAreRejectedPerField() {
        assertThat(post("/api/v1/auth/password/reset", resetBody("whatever", "short")))
                .hasStatus(400)
                .bodyJson().extractingPath("$.errors[0].field").isEqualTo("password");
    }

    private MvcTestResult login(String email, String password) {
        return post("/api/v1/auth/login", """
                {"email":"%s","password":"%s"}""".formatted(email, password));
    }

    private MvcTestResult post(String uri, String json) {
        return mvc.post().uri(uri).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private static String resetBody(String token, String password) {
        return """
                {"token":"%s","password":"%s"}""".formatted(token, password);
    }

    private String verifiedUser() {
        String email = "reset-" + UUID.randomUUID() + "@example.com";
        registerUser.handle(new RegisterUser.Command(email, "Ann", OLD));
        jdbc.sql("UPDATE users SET email_verified = true WHERE email = ?").param(email).update();
        return email;
    }

    private EmailMessage awaitEmail(String to, String subject) {
        await().atMost(Duration.ofSeconds(10)).until(() -> outbox.stream()
                .anyMatch(m -> m.to().equals(to) && m.subject().equals(subject)));
        return outbox.stream().filter(m -> m.to().equals(to) && m.subject().equals(subject)).findFirst().orElseThrow();
    }

    private static String tokenIn(EmailMessage message) {
        var matcher = TOKEN.matcher(message.textBody());
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }
}
