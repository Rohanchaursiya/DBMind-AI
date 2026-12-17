package ai.dbmind.adapter.spi;

/** Discovery could not complete. The message is shown to users and must not contain secrets. */
public class DiscoveryException extends RuntimeException {

    public DiscoveryException(String message, Throwable cause) {
        super(message, cause);
    }
}
