package ai.dbmind.api.shared.mail;

/** Delivers email. Throws on failure, so event listeners are retried by the outbox. */
public interface EmailSender {

    void send(EmailMessage message);
}
