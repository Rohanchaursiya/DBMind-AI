package ai.dbmind.api.connection.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * What happened when DBMind tried to connect.
 *
 * @param capabilities what the account's permissions allow (names of the adapter's capabilities)
 * @param warnings     things the user should fix, such as a missing monitoring role
 * @param error        why it failed; never contains the secret
 */
public record TestOutcome(boolean ok, String serverVersion, List<String> capabilities, List<String> warnings,
        String error, Duration duration, Instant checkedAt) {

    public TestOutcome {
        capabilities = List.copyOf(capabilities);
        warnings = List.copyOf(warnings);
    }

    public static TestOutcome failed(String error, Duration duration, Instant checkedAt) {
        return new TestOutcome(false, null, List.of(), List.of(), error, duration, checkedAt);
    }
}
