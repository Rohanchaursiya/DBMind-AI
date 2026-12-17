package ai.dbmind.core.crypto;

import java.util.Objects;

/**
 * The plaintext format of a connection secret before encryption: one kind marker followed by the
 * value. Shared by every process that encrypts or decrypts connection secrets, so they agree on it.
 */
public final class SecretCodec {

    public enum Kind {
        PASSWORD('P'),
        CONNECTION_STRING('C');

        private final char marker;

        Kind(char marker) {
            this.marker = marker;
        }
    }

    /** A decoded secret. Never log it. */
    public record Secret(Kind kind, String value) {

        public Secret {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(value, "value");
        }

        @Override
        public String toString() {
            return "Secret[" + kind + ", redacted]";
        }
    }

    private SecretCodec() {}

    public static String encode(Secret secret) {
        return secret.kind().marker + secret.value();
    }

    public static Secret decode(String plaintext) {
        if (plaintext == null || plaintext.isEmpty()) {
            throw new IllegalArgumentException("Empty secret");
        }
        String value = plaintext.substring(1);
        for (Kind kind : Kind.values()) {
            if (kind.marker == plaintext.charAt(0)) {
                return new Secret(kind, value);
            }
        }
        throw new IllegalArgumentException("Unknown secret kind");
    }
}
