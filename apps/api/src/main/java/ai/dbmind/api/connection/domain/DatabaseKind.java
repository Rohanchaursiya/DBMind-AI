package ai.dbmind.api.connection.domain;

/** The engines this module can store connections for. Mirrors the adapter SPI's DatabaseType. */
public enum DatabaseKind {
    POSTGRESQL,
    MONGODB
}
