package ai.dbmind.api.identity.domain;

import java.util.UUID;

/** Someone tried to register with an email that already has a verified account. */
public record RegistrationAttemptedForExistingAccount(UUID userId) {}
