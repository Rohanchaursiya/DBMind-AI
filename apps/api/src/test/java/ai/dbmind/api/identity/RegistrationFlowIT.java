package ai.dbmind.api.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import ai.dbmind.api.TestcontainersConfiguration;
import ai.dbmind.api.shared.mail.EmailMessage;
import ai.dbmind.api.shared.mail.EmailSender;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** The whole registration flow over HTTP, against a real Postgres, with emails captured in memory. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, RegistrationFlowIT.CapturedMail.class})
class RegistrationFlowIT {

    private static final Pattern TOKEN = Pattern.compile("token=([A-Za-z0-9_-]+)");

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    List<EmailMessage> outbox;

    @Test
    void registerThenVerifyThroughTheEmailLink() {
        String email = uniqueEmail();

        assertThat(post("/api/v1/auth/register", registration(email))).hasStatus(202);

        EmailMessage message = awaitEmailTo(email);
        assertThat(message.subject()).isEqualTo("Confirm your email for DBMind AI");
        assertThat(isVerified(email)).isFalse();

        assertThat(post("/api/v1/auth/verify-email", "{\"token\":\"%s\"}".formatted(tokenIn(message))))
                .hasStatus(204);
        assertThat(isVerified(email)).isTrue();

        // The same link cannot be used twice.
        assertThat(post("/api/v1/auth/verify-email", "{\"token\":\"%s\"}".formatted(tokenIn(message))))
                .hasStatus(422)
                .bodyJson().extractingPath("$.code").isEqualTo("auth.verification_token_invalid");
    }

    @Test
    void registeringAVerifiedEmailAgainLooksTheSameButSendsANotice() {
        String email = uniqueEmail();
        post("/api/v1/auth/register", registration(email));
        post("/api/v1/auth/verify-email", "{\"token\":\"%s\"}".formatted(tokenIn(awaitEmailTo(email))));

        assertThat(post("/api/v1/auth/register", registration(email))).hasStatus(202);

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(emailsTo(email))
                .extracting(EmailMessage::subject).contains("You already have a DBMind AI account"));
        assertThat(jdbc.sql("SELECT count(*) FROM users WHERE email = ?").param(email).query(Long.class).single())
                .isEqualTo(1);
    }

    @Test
    void storesOnlyHashesOfTokensAndPasswords() {
        String email = uniqueEmail();
        post("/api/v1/auth/register", registration(email));
        String token = tokenIn(awaitEmailTo(email));

        String storedHash = jdbc.sql("""
                SELECT t.token_hash FROM email_verification_tokens t JOIN users u ON u.id = t.user_id
                WHERE u.email = ?""").param(email).query(String.class).single();
        String passwordHash = jdbc.sql("SELECT password_hash FROM users WHERE email = ?")
                .param(email).query(String.class).single();

        assertThat(storedHash).isNotEqualTo(token).hasSize(64);
        assertThat(passwordHash).startsWith("{argon2}").doesNotContain("correct horse battery");
    }

    @Test
    void invalidInputIsReportedPerField() {
        assertThat(post("/api/v1/auth/register", """
                {"email":"not-an-email","password":"short","displayName":""}"""))
                .hasStatus(400)
                .bodyJson().extractingPath("$.errors[*].field").asArray()
                .contains("email", "password", "displayName");
    }

    @Test
    void resendForUnknownEmailIsAcceptedSilently() {
        assertThat(post("/api/v1/auth/verify-email/resend", "{\"email\":\"%s\"}".formatted(uniqueEmail())))
                .hasStatus(202);
    }

    private org.springframework.test.web.servlet.assertj.MvcTestResult post(String uri, String json) {
        return mvc.post().uri(uri).contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private static String registration(String email) {
        return """
                {"email":"%s","password":"correct horse battery","displayName":"Ann"}""".formatted(email);
    }

    private EmailMessage awaitEmailTo(String email) {
        await().atMost(Duration.ofSeconds(10)).until(() -> !emailsTo(email).isEmpty());
        return emailsTo(email).getFirst();
    }

    private List<EmailMessage> emailsTo(String email) {
        return outbox.stream().filter(message -> message.to().equals(email)).toList();
    }

    private boolean isVerified(String email) {
        return jdbc.sql("SELECT email_verified FROM users WHERE email = ?").param(email).query(Boolean.class).single();
    }

    private static String tokenIn(EmailMessage message) {
        var matcher = TOKEN.matcher(message.textBody());
        assertThat(matcher.find()).as("verification link in email").isTrue();
        return matcher.group(1);
    }

    private static String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class CapturedMail {

        @Bean
        List<EmailMessage> outbox() {
            return new CopyOnWriteArrayList<>();
        }

        @Bean
        @Primary
        EmailSender capturingEmailSender(List<EmailMessage> outbox) {
            return outbox::add;
        }
    }
}
