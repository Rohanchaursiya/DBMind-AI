package ai.dbmind.api.identity.domain;

import java.util.UUID;

/** A user asked to reset their password. Carries only the id; the token is created when the email is sent. */
public record PasswordResetRequested(UUID userId) {}
