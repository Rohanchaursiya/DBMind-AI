package ai.dbmind.api.connection.domain;

import java.util.Objects;

/** The secret part of a connection. Never logged, never returned by the API, stored only encrypted. */
public sealed interface ConnectionSecret permits ConnectionSecret.Password, ConnectionSecret.ConnectionString {

    String value();

    record Password(String value) implements ConnectionSecret {

        public Password {
            Objects.requireNonNull(value, "value");
        }

        @Override
        public String toString() {
            return "Password[redacted]";
        }
    }

    /** A full MongoDB URI, which embeds the credentials. */
    record ConnectionString(String value) implements ConnectionSecret {

        public ConnectionString {
            Objects.requireNonNull(value, "value");
        }

        @Override
        public String toString() {
            return "ConnectionString[redacted]";
        }
    }
}
