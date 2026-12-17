package ai.dbmind.api;

import ai.dbmind.api.shared.mail.EmailMessage;
import ai.dbmind.api.shared.mail.EmailSender;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Replaces SMTP with an in-memory outbox that tests can read. */
@TestConfiguration(proxyBeanMethods = false)
public class CapturedMailConfiguration {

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
