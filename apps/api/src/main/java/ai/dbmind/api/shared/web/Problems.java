package ai.dbmind.api.shared.web;

import ai.dbmind.api.shared.error.DomainException;
import ai.dbmind.api.shared.error.ErrorCategory;
import java.net.URI;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

/** Builds RFC 9457 problem details in the API's format: a {@code urn:dbmind:problem:<code>} type and a {@code code}. */
public final class Problems {

    public static final String TYPE_PREFIX = "urn:dbmind:problem:";

    private static final Map<ErrorCategory, HttpStatus> STATUS_BY_CATEGORY = Map.of(
            ErrorCategory.INVALID_INPUT, HttpStatus.UNPROCESSABLE_CONTENT,
            ErrorCategory.UNAUTHENTICATED, HttpStatus.UNAUTHORIZED,
            ErrorCategory.FORBIDDEN, HttpStatus.FORBIDDEN,
            ErrorCategory.NOT_FOUND, HttpStatus.NOT_FOUND,
            ErrorCategory.CONFLICT, HttpStatus.CONFLICT,
            ErrorCategory.RATE_LIMITED, HttpStatus.TOO_MANY_REQUESTS,
            ErrorCategory.UNAVAILABLE, HttpStatus.SERVICE_UNAVAILABLE);

    private Problems() {}

    public static HttpStatus statusOf(DomainException ex) {
        return STATUS_BY_CATEGORY.get(ex.category());
    }

    public static ProblemDetail from(DomainException ex) {
        return of(statusOf(ex), ex.code(), ex.getMessage());
    }

    public static ProblemDetail of(HttpStatus status, String code, String detail) {
        return withCode(ProblemDetail.forStatusAndDetail(status, detail), code);
    }

    public static ProblemDetail withCode(ProblemDetail problem, String code) {
        problem.setType(URI.create(TYPE_PREFIX + code));
        problem.setProperty("code", code);
        return problem;
    }
}
