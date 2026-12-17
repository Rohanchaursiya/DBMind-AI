package ai.dbmind.adapter.spi.schema;

/** Whether the database declares the relationship (a foreign key) or DBMind inferred it from data. */
public enum RelationshipOrigin {
    CONFIRMED,
    INFERRED
}
