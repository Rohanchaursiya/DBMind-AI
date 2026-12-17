package ai.dbmind.api.shared.error;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Base class for expected, business-level failures.
 *
 * <p>The {@code code} is a stable, dot-separated identifier ({@code connection.name_taken}) that
 * clients rely on, so it must never change once released. The message is for humans and may
 * change; it must never contain secrets.
 */
public abstract class DomainException extends RuntimeException {

    private static final Pattern CODE_FORMAT = Pattern.compile("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+");

    private final String code;
    private final ErrorCategory category;

    protected DomainException(ErrorCategory category, String code, String message) {
        super(message);
        this.category = Objects.requireNonNull(category, "category");
        this.code = Objects.requireNonNull(code, "code");
        if (!CODE_FORMAT.matcher(code).matches()) {
            throw new IllegalArgumentException("Error code must look like 'module.reason': " + code);
        }
    }

    public String code() {
        return code;
    }

    public ErrorCategory category() {
        return category;
    }
}
