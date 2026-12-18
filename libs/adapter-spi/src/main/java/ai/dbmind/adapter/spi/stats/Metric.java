package ai.dbmind.adapter.spi.stats;

import java.util.Objects;

/**
 * One measurement. {@code value} is present exactly when the metric is available; {@code reason}
 * explains, in a sentence a user can act on, why it is not.
 */
public record Metric(MetricKey key, MetricStatus status, Double value, String reason) {

    public Metric {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(status, "status");
        if ((status == MetricStatus.AVAILABLE) != (value != null)) {
            throw new IllegalArgumentException("A value is required exactly when the metric is available");
        }
        if (status != MetricStatus.AVAILABLE && (reason == null || reason.isBlank())) {
            throw new IllegalArgumentException("Say why " + key + " is " + status);
        }
    }

    public static Metric available(MetricKey key, double value) {
        return new Metric(key, MetricStatus.AVAILABLE, value, null);
    }

    public static Metric unavailable(MetricKey key, String reason) {
        return new Metric(key, MetricStatus.UNAVAILABLE, null, reason);
    }

    public static Metric notSupported(MetricKey key, String reason) {
        return new Metric(key, MetricStatus.NOT_SUPPORTED, null, reason);
    }
}
