package ai.dbmind.adapter.spi.stats;

/** Never show a missing value as zero: say which kind of missing it is. */
public enum MetricStatus {
    AVAILABLE,
    /** Could be measured, but was not this time (missing permission, no data yet...). */
    UNAVAILABLE,
    /** This engine cannot measure it. */
    NOT_SUPPORTED
}
