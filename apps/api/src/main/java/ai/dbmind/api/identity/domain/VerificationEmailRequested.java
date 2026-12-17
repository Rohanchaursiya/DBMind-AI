package ai.dbmind.api.identity.domain;

import java.util.UUID;

/**
 * Raised when a user should receive a (new) verification email. Carries only the user id: the
 * token is created when the email is sent, so no secret is ever stored in the event log.
 */
public record VerificationEmailRequested(UUID userId) {}
