package ai.dbmind.api.shared.error;

/** The request conflicts with the current state, e.g. a duplicate name. Subclass it per case to give each its own code. */
public class ConflictException extends DomainException {

    public ConflictException(String code, String message) {
        super(ErrorCategory.CONFLICT, code, message);
    }
}
