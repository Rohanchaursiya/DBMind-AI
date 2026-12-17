package ai.dbmind.api.connection.domain;

import ai.dbmind.api.shared.error.InvalidInputException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A MongoDB connection string, parsed just enough to show where it points (hosts, user, TLS)
 * without revealing the password. Full validation happens when the connection is tested.
 */
public record MongoConnectionString(String raw, String hosts, String username, boolean tls, boolean srv) {

    // scheme://[user[:password]@]hosts[/[database]][?options]
    private static final Pattern SHAPE =
            Pattern.compile("^(mongodb(?:\\+srv)?)://(?:([^:@/]*)(?::[^@/]*)?@)?([^/?]+)(?:/[^?]*)?(?:\\?(.*))?$");

    public static MongoConnectionString parse(String raw) {
        String value = raw == null ? "" : raw.strip();
        Matcher matcher = SHAPE.matcher(value);
        if (!matcher.matches()) {
            throw new InvalidConnectionStringException();
        }
        boolean srv = matcher.group(1).equals("mongodb+srv");
        String user = matcher.group(2) == null || matcher.group(2).isEmpty()
                ? null
                : URLDecoder.decode(matcher.group(2), StandardCharsets.UTF_8);
        String options = matcher.group(4) == null ? "" : matcher.group(4).toLowerCase(Locale.ROOT);
        boolean tlsOption = options.matches("(^|.*&)(tls|ssl)=true(&.*|$)");
        boolean tlsDisabled = options.matches("(^|.*&)(tls|ssl)=false(&.*|$)");
        // SRV connections use TLS unless explicitly disabled.
        boolean tls = tlsOption || (srv && !tlsDisabled);
        return new MongoConnectionString(value, matcher.group(3), user, tls, srv);
    }

    public Endpoint.Mongo endpoint(String databaseName) {
        return new Endpoint.Mongo(hosts, username, databaseName, tls);
    }

    @Override
    public String toString() {
        return "MongoConnectionString[hosts=%s, username=%s, tls=%s, srv=%s]".formatted(hosts, username, tls, srv);
    }

    public static final class InvalidConnectionStringException extends InvalidInputException {

        InvalidConnectionStringException() {
            super("connection.invalid_connection_string",
                    "Enter a connection string that starts with mongodb:// or mongodb+srv://.");
        }
    }
}
