package ai.dbmind.api.shared.error;

/** The caller is known but lacks the required role. Subclass it per case to give each its own code. */
public class ForbiddenException extends DomainException {

    public ForbiddenException(String code, String message) {
        super(ErrorCategory.FORBIDDEN, code, message);
    }
}
