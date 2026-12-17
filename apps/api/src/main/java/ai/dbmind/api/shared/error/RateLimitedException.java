package ai.dbmind.api.shared.error;

/** Too many attempts; the caller should retry later. Subclass it per case to give each its own code. */
public class RateLimitedException extends DomainException {

    public RateLimitedException(String code, String message) {
        super(ErrorCategory.RATE_LIMITED, code, message);
    }
}
