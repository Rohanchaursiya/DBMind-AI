package ai.dbmind.api.connection.domain;

/** PENDING until tested. Changing how to connect makes a connection PENDING again. */
public enum ConnectionStatus {
    PENDING,
    CONNECTED,
    FAILED,
    DISCONNECTED
}
