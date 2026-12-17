package ai.dbmind.api.identity.application;

import ai.dbmind.api.identity.domain.EmailAddress;
import ai.dbmind.api.identity.domain.InvalidEmailException;
import ai.dbmind.api.identity.domain.PasswordResetRequested;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Starts a password reset. Silent for unknown emails, so it cannot be used to discover accounts;
 * throttling happens when the email is sent.
 */
@Service
public class RequestPasswordReset {

    private final Users users;
    private final ApplicationEventPublisher events;

    RequestPasswordReset(Users users, ApplicationEventPublisher events) {
        this.users = users;
        this.events = events;
    }

    @Transactional
    public void handle(String email) {
        EmailAddress address;
        try {
            address = EmailAddress.of(email);
        } catch (InvalidEmailException e) {
            return; // nothing could match; answer exactly as for an unknown account
        }
        users.findByEmail(address).ifPresent(user -> events.publishEvent(new PasswordResetRequested(user.id())));
    }
}
