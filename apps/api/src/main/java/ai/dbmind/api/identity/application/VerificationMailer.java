package ai.dbmind.api.identity.application;

import ai.dbmind.api.identity.domain.EmailVerificationToken;
import ai.dbmind.api.identity.domain.User;
import ai.dbmind.api.shared.id.IdGenerator;
import ai.dbmind.api.shared.mail.EmailSender;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Issues verification tokens and sends the emails that carry them. */
@Component
class VerificationMailer {

    private static final Logger log = LoggerFactory.getLogger(VerificationMailer.class);

    private final Users users;
    private final VerificationTokens tokens;
    private final SecureTokens secureTokens;
    private final IdentityEmails emails;
    private final EmailSender emailSender;
    private final IdGenerator ids;
    private final Clock clock;
    private final IdentityProperties properties;

    VerificationMailer(Users users, VerificationTokens tokens, SecureTokens secureTokens, IdentityEmails emails,
            EmailSender emailSender, IdGenerator ids, Clock clock, IdentityProperties properties) {
        this.users = users;
        this.tokens = tokens;
        this.secureTokens = secureTokens;
        this.emails = emails;
        this.emailSender = emailSender;
        this.ids = ids;
        this.clock = clock;
        this.properties = properties;
    }

    @Transactional
    public void sendVerification(UUID userId) {
        User user = users.findById(userId).orElse(null);
        if (user == null || user.isEmailVerified()) {
            return;
        }
        Instant now = clock.instant();
        boolean throttled = tokens.latestIssuedAt(userId)
                .map(last -> last.plus(properties.resendCooldown()).isAfter(now))
                .orElse(false);
        if (throttled) {
            log.info("Skipping verification email for user {}: sent less than {} ago", userId,
                    properties.resendCooldown());
            return;
        }

        var issued = secureTokens.issue();
        tokens.add(EmailVerificationToken.issue(ids.newId(), userId, issued.hash(), now,
                properties.verificationTokenTtl()));
        // Sent inside the transaction: if sending fails, the token is rolled back and the outbox retries.
        emailSender.send(emails.verification(user, issued.raw()));
    }

    public void sendAccountExistsNotice(UUID userId) {
        users.findById(userId).ifPresent(user -> emailSender.send(emails.accountExists(user)));
    }
}
