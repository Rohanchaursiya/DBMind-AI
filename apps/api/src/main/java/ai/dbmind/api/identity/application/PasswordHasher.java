package ai.dbmind.api.identity.application;

/** Port: one-way password hashing. */
public interface PasswordHasher {

    String hash(String rawPassword);
}
