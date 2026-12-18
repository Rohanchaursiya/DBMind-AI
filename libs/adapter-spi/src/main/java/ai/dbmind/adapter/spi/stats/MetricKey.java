package ai.dbmind.adapter.spi.stats;

/** The metrics every engine reports. An engine that cannot measure one reports it as not supported. */
public enum MetricKey {
    /** On disk, including indexes. */
    DATABASE_SIZE(MetricUnit.BYTES),
    INDEX_SIZE(MetricUnit.BYTES),
    INDEX_COUNT(MetricUnit.COUNT),
    /** Rows or documents, from the engine's own statistics, not counted. */
    ESTIMATED_ROWS(MetricUnit.COUNT),
    /** Sessions connected to the server (Postgres: to this database). */
    CONNECTIONS(MetricUnit.COUNT),
    /** Share of reads served from memory, 0 to 1. */
    CACHE_HIT_RATIO(MetricUnit.RATIO),
    UPTIME(MetricUnit.SECONDS);

    private final MetricUnit unit;

    MetricKey(MetricUnit unit) {
        this.unit = unit;
    }

    public MetricUnit unit() {
        return unit;
    }
}
