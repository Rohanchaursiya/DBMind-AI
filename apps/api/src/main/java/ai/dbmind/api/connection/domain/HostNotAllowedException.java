package ai.dbmind.api.connection.domain;

import ai.dbmind.api.shared.error.InvalidInputException;

/** The host resolves to a network DBMind must never connect to (e.g. cloud metadata, loopback). */
public class HostNotAllowedException extends InvalidInputException {

    public HostNotAllowedException(String host) {
        super("connection.host_not_allowed",
                "DBMind cannot connect to %s: it points to a private or reserved network.".formatted(host));
    }
}
