package ai.dbmind.api.identity.application;

import ai.dbmind.api.identity.domain.OneTimeToken;
import ai.dbmind.api.identity.domain.TokenPurpose;
import ai.dbmind.api.identity.domain.User;
import ai.dbmind.api.shared.id.IdGenerator;
import ai.dbmind.api.shared.mail.EmailMessage;
import ai.dbmind.api.shared.mail.EmailSender;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.function.BiFunction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Sends account emails. Emails that carry a link issue a one-time token, at most once per cooldown. */
@Component
class AccountMailer {

    private static final Logger log = LoggerFactory.getLogger(AccountMailer.class);

    private final Users users;
    private final OneTimeTokens tokens;
    private final SecureTokens secureTokens;
    private final IdentityEmails emails;
    private final EmailSender emailSender;
    private final IdGenerator ids;
    private final Clock clock;
    private final IdentityProperties properties;

    AccountMailer(Users users, OneTimeTokens tokens, SecureTokens secureTokens, IdentityEmails emails,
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
        users.findById(userId)
                .filter(user -> !user.isEmailVerified())
                .ifPresent(user -> sendWithToken(user, TokenPurpose.EMAIL_VERIFICATION,
                        properties.verificationTokenTtl(), emails::verification));
    }

    @Transactional
    public void sendPasswordReset(UUID userId) {
        users.findById(userId).ifPresent(user -> sendWithToken(user, TokenPurpose.PASSWORD_RESET,
                properties.passwordResetTokenTtl(), emails::passwordReset));
    }

    public void sendAccountExistsNotice(UUID userId) {
        users.findById(userId).ifPresent(user -> emailSender.send(emails.accountExists(user)));
    }

    private void sendWithToken(User user, TokenPurpose purpose, Duration ttl,
            BiFunction<User, String, EmailMessage> compose) {
        Instant now = clock.instant();
        boolean throttled = tokens.latestIssuedAt(user.id(), purpose)
                .map(last -> last.plus(properties.resendCooldown()).isAfter(now))
                .orElse(false);
        if (throttled) {
            log.info("Skipping {} email for user {}: sent less than {} ago", purpose, user.id(),
                    properties.resendCooldown());
            return;
        }
        var issued = secureTokens.issue();
        tokens.add(OneTimeToken.issue(ids.newId(), user.id(), purpose, issued.hash(), now, ttl));
        // Sent inside the transaction: if sending fails, the token is rolled back and the outbox retries.
        emailSender.send(compose.apply(user, issued.raw()));
    }
}
