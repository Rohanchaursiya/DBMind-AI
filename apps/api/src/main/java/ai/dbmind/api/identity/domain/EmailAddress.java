package ai.dbmind.api.identity.domain;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * A normalized email address. Stored lower-cased and trimmed so {@code Ann@Example.com} and
 * {@code ann@example.com} are the same account.
 */
public record EmailAddress(String value) {

    private static final int MAX_LENGTH = 254;
    // Deliberately permissive: the only real validation is the verification email itself.
    private static final Pattern SHAPE = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    public EmailAddress {
        if (value == null) {
            throw new InvalidEmailException();
        }
        value = value.trim().toLowerCase(Locale.ROOT);
        if (value.length() > MAX_LENGTH || !SHAPE.matcher(value).matches()) {
            throw new InvalidEmailException();
        }
    }

    public static EmailAddress of(String raw) {
        return new EmailAddress(raw);
    }

    public String localPart() {
        return value.substring(0, value.indexOf('@'));
    }

    @Override
    public String toString() {
        return value;
    }
}
