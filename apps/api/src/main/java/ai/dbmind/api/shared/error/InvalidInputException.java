package ai.dbmind.api.shared.error;

/** The request is well-formed but breaks a business rule. Subclass it per case to give each its own code. */
public class InvalidInputException extends DomainException {

    public InvalidInputException(String code, String message) {
        super(ErrorCategory.INVALID_INPUT, code, message);
    }
}
