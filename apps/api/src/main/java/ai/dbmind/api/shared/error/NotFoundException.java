package ai.dbmind.api.shared.error;

/** The requested resource does not exist, or the caller may not see it. Subclass it per case to give each its own code. */
public class NotFoundException extends DomainException {

    public NotFoundException(String code, String message) {
        super(ErrorCategory.NOT_FOUND, code, message);
    }
}
