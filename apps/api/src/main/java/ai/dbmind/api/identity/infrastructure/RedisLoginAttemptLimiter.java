package ai.dbmind.api.identity.infrastructure;

import ai.dbmind.api.identity.application.LoginAttemptLimiter;
import ai.dbmind.api.identity.application.SessionProperties;
import ai.dbmind.api.identity.domain.TooManyLoginAttemptsException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Fixed-window failure counters in Redis, shared by all API instances. Keys contain a hash of the
 * email rather than the email itself, so Redis holds no personal data.
 */
@Component
class RedisLoginAttemptLimiter implements LoginAttemptLimiter {

    private static final String PREFIX = "dbmind:login-failures:";

    private final StringRedisTemplate redis;
    private final SessionProperties properties;

    RedisLoginAttemptLimiter(StringRedisTemplate redis, SessionProperties properties) {
        this.redis = redis;
        this.properties = properties;
    }

    @Override
    public void checkAllowed(String accountKey, String clientAddress) {
        if (count(accountKey(accountKey)) >= properties.maxFailedAttemptsPerAccount()
                || count(clientKey(clientAddress)) >= properties.maxFailedAttemptsPerClient()) {
            throw new TooManyLoginAttemptsException();
        }
    }

    @Override
    public void recordFailure(String accountKey, String clientAddress) {
        increment(accountKey(accountKey));
        increment(clientKey(clientAddress));
    }

    @Override
    public void reset(String accountKey) {
        redis.delete(accountKey(accountKey));
    }

    private long count(String key) {
        String value = redis.opsForValue().get(key);
        return value == null ? 0 : Long.parseLong(value);
    }

    private void increment(String key) {
        Long attempts = redis.opsForValue().increment(key);
        if (attempts != null && attempts == 1) {
            redis.expire(key, properties.attemptWindow());
        }
    }

    private static String accountKey(String accountKey) {
        return PREFIX + "account:" + sha256(accountKey);
    }

    private static String clientKey(String clientAddress) {
        return PREFIX + "client:" + sha256(String.valueOf(clientAddress));
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
