package ai.dbmind.api.identity.domain;

import java.util.Locale;

/**
 * Rules for new passwords, following NIST SP 800-63B: length matters, composition rules do not.
 * The upper bound keeps hashing cost predictable.
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 12;
    public static final int MAX_LENGTH = 128;

    private PasswordPolicy() {}

    public static void check(String password, EmailAddress email) {
        if (password == null || password.length() < MIN_LENGTH || password.length() > MAX_LENGTH) {
            throw new WeakPasswordException("Use between %d and %d characters.".formatted(MIN_LENGTH, MAX_LENGTH));
        }
        String lower = password.toLowerCase(Locale.ROOT);
        if (lower.contains(email.value()) || lower.contains(email.localPart())) {
            throw new WeakPasswordException("Your password must not contain your email address.");
        }
    }
}
