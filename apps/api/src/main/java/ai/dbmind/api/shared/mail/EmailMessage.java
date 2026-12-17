package ai.dbmind.api.shared.mail;

import java.util.Objects;

/** A plain-text email to one recipient. */
public record EmailMessage(String to, String subject, String textBody) {

    public EmailMessage {
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(textBody, "textBody");
    }

    @Override
    public String toString() {
        // Bodies can contain one-time links; never log them.
        return "EmailMessage[to=%s, subject=%s]".formatted(to, subject);
    }
}
