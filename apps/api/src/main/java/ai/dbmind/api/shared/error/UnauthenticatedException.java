package ai.dbmind.api.shared.error;

/** The caller is not signed in, or their credentials or session are not valid. */
public class UnauthenticatedException extends DomainException {

    public UnauthenticatedException(String code, String message) {
        super(ErrorCategory.UNAUTHENTICATED, code, message);
    }
}
