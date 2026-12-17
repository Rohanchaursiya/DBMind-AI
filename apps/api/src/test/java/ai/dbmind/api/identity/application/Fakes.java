package ai.dbmind.api.identity.application;

import ai.dbmind.api.identity.domain.EmailAddress;
import ai.dbmind.api.identity.domain.EmailVerificationToken;
import ai.dbmind.api.identity.domain.User;
import ai.dbmind.api.shared.audit.AuditEvent;
import ai.dbmind.api.shared.audit.AuditTrail;
import ai.dbmind.api.shared.mail.EmailMessage;
import ai.dbmind.api.shared.mail.EmailSender;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;

/** In-memory implementations of the identity ports, for fast use-case tests without Spring. */
final class Fakes {

    private Fakes() {}

    static final class InMemoryUsers implements Users {

        final Map<UUID, User> byId = new HashMap<>();

        @Override
        public Optional<User> findById(UUID id) {
            return Optional.ofNullable(byId.get(id));
        }

        @Override
        public Optional<User> findByEmail(EmailAddress email) {
            return byId.values().stream().filter(user -> user.email().equals(email)).findFirst();
        }

        @Override
        public void add(User user) {
            byId.put(user.id(), user);
        }

        @Override
        public void update(User user) {
            byId.put(user.id(), user);
        }
    }

    static final class InMemoryTokens implements VerificationTokens {

        final Map<UUID, EmailVerificationToken> byId = new HashMap<>();

        @Override
        public void add(EmailVerificationToken token) {
            byId.put(token.id(), token);
        }

        @Override
        public void update(EmailVerificationToken token) {
            byId.put(token.id(), token);
        }

        @Override
        public Optional<EmailVerificationToken> findByHash(String tokenHash) {
            return byId.values().stream().filter(token -> token.tokenHash().equals(tokenHash)).findFirst();
        }

        @Override
        public Optional<Instant> latestIssuedAt(UUID userId) {
            return byId.values().stream()
                    .filter(token -> token.userId().equals(userId))
                    .map(EmailVerificationToken::createdAt)
                    .max(Instant::compareTo);
        }

        @Override
        public void revokeOutstanding(UUID userId, Instant now) {
            byId.values().stream()
                    .filter(token -> token.userId().equals(userId) && token.usedAt() == null)
                    .forEach(token -> token.consume(now));
        }
    }

    static final class RecordingEvents implements ApplicationEventPublisher {

        final List<Object> published = new ArrayList<>();

        @Override
        public void publishEvent(Object event) {
            published.add(event);
        }
    }

    static final class RecordingAuditTrail implements AuditTrail {

        final List<AuditEvent> recorded = new ArrayList<>();

        @Override
        public void record(AuditEvent event) {
            recorded.add(event);
        }
    }

    static final class RecordingEmailSender implements EmailSender {

        final List<EmailMessage> sent = new ArrayList<>();

        @Override
        public void send(EmailMessage message) {
            sent.add(message);
        }
    }

    /** Stands in for Argon2 so tests stay fast. */
    static final PasswordHasher PLAIN_HASHER = raw -> "{test}" + raw;
}
