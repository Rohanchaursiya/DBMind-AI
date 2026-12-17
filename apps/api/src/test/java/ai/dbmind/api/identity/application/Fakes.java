package ai.dbmind.api.identity.application;

import ai.dbmind.api.identity.domain.EmailAddress;
import ai.dbmind.api.identity.domain.OneTimeToken;
import ai.dbmind.api.identity.domain.TokenPurpose;
import ai.dbmind.api.identity.domain.RefreshToken;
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

    static final class InMemoryTokens implements OneTimeTokens {

        final Map<UUID, OneTimeToken> byId = new HashMap<>();

        @Override
        public void add(OneTimeToken token) {
            byId.put(token.id(), token);
        }

        @Override
        public void update(OneTimeToken token) {
            byId.put(token.id(), token);
        }

        @Override
        public Optional<OneTimeToken> findByHash(String tokenHash) {
            return byId.values().stream().filter(token -> token.tokenHash().equals(tokenHash)).findFirst();
        }

        @Override
        public Optional<Instant> latestIssuedAt(UUID userId, TokenPurpose purpose) {
            return byId.values().stream()
                    .filter(token -> token.userId().equals(userId) && token.purpose() == purpose)
                    .map(OneTimeToken::createdAt)
                    .max(Instant::compareTo);
        }

        @Override
        public void revokeOutstanding(UUID userId, TokenPurpose purpose, Instant now) {
            byId.values().stream()
                    .filter(token -> token.userId().equals(userId) && token.purpose() == purpose
                            && token.usedAt() == null)
                    .forEach(token -> token.markUsed(now));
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
    static final PasswordHasher PLAIN_HASHER = new PasswordHasher() {
        @Override
        public String hash(String rawPassword) {
            return "{test}" + rawPassword;
        }

        @Override
        public boolean matches(String rawPassword, String hash) {
            return hash.equals("{test}" + rawPassword);
        }
    };

    static final class InMemoryRefreshTokens implements RefreshTokens {

        final Map<UUID, RefreshToken> byId = new HashMap<>();

        @Override
        public void add(RefreshToken token) {
            byId.put(token.id(), token);
        }

        @Override
        public void update(RefreshToken token) {
            byId.put(token.id(), token);
        }

        @Override
        public Optional<RefreshToken> findByHash(String tokenHash) {
            return byId.values().stream().filter(token -> token.tokenHash().equals(tokenHash)).findFirst();
        }

        @Override
        public void revokeFamily(UUID familyId, Instant now) {
            byId.values().stream().filter(token -> token.familyId().equals(familyId)).forEach(token -> token.revoke(now));
        }

        @Override
        public void revokeAllForUser(UUID userId, Instant now) {
            byId.values().stream().filter(token -> token.userId().equals(userId)).forEach(token -> token.revoke(now));
        }

        long activeInFamily(UUID familyId) {
            return byId.values().stream().filter(t -> t.familyId().equals(familyId) && !t.isRevoked()).count();
        }
    }

    /** Access tokens that are readable in assertions: "access-for-<userId>". */
    static final AccessTokens FAKE_ACCESS_TOKENS =
            (userId, now) -> new AccessTokens.IssuedAccessToken("access-for-" + userId, now.plusSeconds(900));

    static final class CountingLimiter implements LoginAttemptLimiter {

        final Map<String, Integer> failures = new HashMap<>();
        int limit = Integer.MAX_VALUE;

        @Override
        public void checkAllowed(String accountKey, String clientAddress) {
            if (failures.getOrDefault(accountKey, 0) >= limit) {
                throw new ai.dbmind.api.identity.domain.TooManyLoginAttemptsException();
            }
        }

        @Override
        public void recordFailure(String accountKey, String clientAddress) {
            failures.merge(accountKey, 1, Integer::sum);
        }

        @Override
        public void reset(String accountKey) {
            failures.remove(accountKey);
        }
    }
}
