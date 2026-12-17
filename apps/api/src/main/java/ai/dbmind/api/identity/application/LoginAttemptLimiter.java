package ai.dbmind.api.identity.application;

/**
 * Port: slows down password guessing. Failed attempts are counted per account and per client
 * address within a time window.
 */
public interface LoginAttemptLimiter {

    /** Throws {@code TooManyLoginAttemptsException} when either limit is reached. */
    void checkAllowed(String accountKey, String clientAddress);

    void recordFailure(String accountKey, String clientAddress);

    /** Clears the account's counter after a successful sign-in. */
    void reset(String accountKey);
}
