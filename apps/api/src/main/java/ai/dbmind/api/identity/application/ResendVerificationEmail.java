package ai.dbmind.api.identity.application;

import ai.dbmind.api.identity.domain.EmailAddress;
import ai.dbmind.api.identity.domain.VerificationEmailRequested;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Requests a new verification email. Silent when the account does not exist or is already
 * verified, so it cannot be used to discover accounts. Throttling happens when the email is sent.
 */
@Service
public class ResendVerificationEmail {

    private final Users users;
    private final ApplicationEventPublisher events;

    public ResendVerificationEmail(Users users, ApplicationEventPublisher events) {
        this.users = users;
        this.events = events;
    }

    @Transactional
    public void handle(String email) {
        users.findByEmail(EmailAddress.of(email))
                .filter(user -> !user.isEmailVerified())
                .ifPresent(user -> events.publishEvent(new VerificationEmailRequested(user.id())));
    }
}
