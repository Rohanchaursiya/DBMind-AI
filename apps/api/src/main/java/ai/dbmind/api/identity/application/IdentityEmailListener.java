package ai.dbmind.api.identity.application;

import ai.dbmind.api.identity.domain.PasswordResetRequested;
import ai.dbmind.api.identity.domain.RegistrationAttemptedForExistingAccount;
import ai.dbmind.api.identity.domain.VerificationEmailRequested;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Sends emails after the transaction that requested them commits, so a rolled-back registration
 * never sends mail and a slow mail server never slows down the API response. Failed deliveries
 * stay in the event publication log and are retried.
 */
@Component
class IdentityEmailListener {

    private final AccountMailer mailer;

    IdentityEmailListener(AccountMailer mailer) {
        this.mailer = mailer;
    }

    @ApplicationModuleListener
    void on(VerificationEmailRequested event) {
        mailer.sendVerification(event.userId());
    }

    @ApplicationModuleListener
    void on(RegistrationAttemptedForExistingAccount event) {
        mailer.sendAccountExistsNotice(event.userId());
    }

    @ApplicationModuleListener
    void on(PasswordResetRequested event) {
        mailer.sendPasswordReset(event.userId());
    }
}
