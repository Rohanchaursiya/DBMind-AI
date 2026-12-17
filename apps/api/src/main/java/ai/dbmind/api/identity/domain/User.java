package ai.dbmind.api.identity.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** A person with a DBMind account. Aggregate root of the identity module. */
public final class User {

    private static final int MAX_DISPLAY_NAME = 100;

    private final UUID id;
    private final EmailAddress email;
    private final String displayName;
    private String passwordHash;
    private final Instant createdAt;
    private boolean emailVerified;

    private User(UUID id, EmailAddress email, String displayName, String passwordHash, boolean emailVerified,
            Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.email = Objects.requireNonNull(email, "email");
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash");
        this.emailVerified = emailVerified;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    /** A new, unverified account. The password must already be hashed. */
    public static User register(UUID id, EmailAddress email, String displayName, String passwordHash, Instant now) {
        String name = displayName == null ? "" : displayName.strip();
        if (name.isEmpty() || name.length() > MAX_DISPLAY_NAME) {
            throw new InvalidDisplayNameException(MAX_DISPLAY_NAME);
        }
        return new User(id, email, name, passwordHash, false, now);
    }

    /** Rebuilds a user from storage. */
    public static User restore(UUID id, EmailAddress email, String displayName, String passwordHash,
            boolean emailVerified, Instant createdAt) {
        return new User(id, email, displayName, passwordHash, emailVerified, createdAt);
    }

    /** Replaces the password. The new value must already be hashed and checked against the policy. */
    public void changePassword(String newPasswordHash) {
        this.passwordHash = Objects.requireNonNull(newPasswordHash, "newPasswordHash");
    }

    /** Idempotent: verifying twice is not an error. */
    public void markEmailVerified() {
        this.emailVerified = true;
    }

    public UUID id() {
        return id;
    }

    public EmailAddress email() {
        return email;
    }

    public String displayName() {
        return displayName;
    }

    public String passwordHash() {
        return passwordHash;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
