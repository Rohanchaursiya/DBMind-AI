package ai.dbmind.api.identity.application;

import ai.dbmind.api.identity.domain.User;
import ai.dbmind.api.shared.mail.EmailMessage;
import java.net.URI;
import java.time.Duration;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

/** Composes the identity module's emails. Wording lives here, delivery in {@code EmailSender}. */
@Component
class IdentityEmails {

    private final IdentityProperties properties;

    IdentityEmails(IdentityProperties properties) {
        this.properties = properties;
    }

    EmailMessage verification(User user, String rawToken) {
        URI link = linkWithToken("/verify-email", rawToken);
        return new EmailMessage(user.email().value(), "Confirm your email for DBMind AI", """
                Hi %s,

                Confirm your email address to finish creating your DBMind AI account:

                %s

                This link expires in %s. If you did not sign up, you can ignore this email.
                """.formatted(user.displayName(), link, humanize(properties.verificationTokenTtl())));
    }

    EmailMessage passwordReset(User user, String rawToken) {
        URI link = linkWithToken("/reset-password", rawToken);
        return new EmailMessage(user.email().value(), "Reset your DBMind AI password", """
                Hi %s,

                We received a request to reset the password for your DBMind AI account. Choose a new one here:

                %s

                This link expires in %s and can be used once. If you did not ask for this, you can ignore
                this email: your password has not changed.
                """.formatted(user.displayName(), link, humanize(properties.passwordResetTokenTtl())));
    }

    EmailMessage accountExists(User user) {
        URI signIn = UriComponentsBuilder.fromUri(properties.webBaseUrl()).path("/login").build().toUri();
        return new EmailMessage(user.email().value(), "You already have a DBMind AI account", """
                Hi %s,

                Someone tried to create a DBMind AI account with this email address, but you already have one.
                Sign in here: %s

                If this was not you, you can ignore this email. Your account has not changed.
                """.formatted(user.displayName(), signIn));
    }

    private URI linkWithToken(String path, String rawToken) {
        return UriComponentsBuilder.fromUri(properties.webBaseUrl())
                .path(path)
                .queryParam("token", rawToken)
                .build()
                .toUri();
    }

    private static String humanize(Duration duration) {
        long hours = duration.toHours();
        return hours >= 1 ? hours + (hours == 1 ? " hour" : " hours") : duration.toMinutes() + " minutes";
    }
}
