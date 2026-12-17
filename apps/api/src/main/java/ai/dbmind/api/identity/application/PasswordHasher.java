package ai.dbmind.api.identity.application;

/** Port: one-way password hashing. */
public interface PasswordHasher {

    String hash(String rawPassword);

    /** Constant-time comparison of a raw password with a stored hash. */
    boolean matches(String rawPassword, String hash);
}
