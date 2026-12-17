package ai.dbmind.api.shared.error;

/**
 * What kind of failure a domain exception represents. Deliberately free of HTTP: the web layer
 * maps categories to status codes, so domain and application code stay transport-agnostic.
 */
public enum ErrorCategory {
    INVALID_INPUT,
    UNAUTHENTICATED,
    FORBIDDEN,
    NOT_FOUND,
    CONFLICT,
    RATE_LIMITED,
    UNAVAILABLE
}
