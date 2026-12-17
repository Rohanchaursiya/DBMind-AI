package ai.dbmind.core.net;

/** A host resolves to an address DBMind must not connect to. */
public class BlockedHostException extends RuntimeException {

    private final String host;

    public BlockedHostException(String host) {
        super("Connections to " + host + " are not allowed: it points to a private or reserved network.");
        this.host = host;
    }

    public String host() {
        return host;
    }
}
