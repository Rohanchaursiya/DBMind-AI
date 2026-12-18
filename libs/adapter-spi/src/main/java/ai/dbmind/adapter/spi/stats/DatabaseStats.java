package ai.dbmind.adapter.spi.stats;

import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** One reading of every {@link MetricKey}; a metric an adapter did not report is unavailable. */
public record DatabaseStats(List<Metric> metrics) {

    static final String NOT_REPORTED = "This metric was not reported.";

    public DatabaseStats {
        var byKey = new EnumMap<MetricKey, Metric>(MetricKey.class);
        for (Metric metric : metrics) {
            if (byKey.put(metric.key(), metric) != null) {
                throw new IllegalArgumentException("Duplicate metric " + metric.key());
            }
        }
        for (MetricKey key : MetricKey.values()) {
            byKey.computeIfAbsent(key, k -> Metric.unavailable(k, NOT_REPORTED));
        }
        metrics = List.copyOf(byKey.values());
    }

    public static DatabaseStats of(Collection<Metric> metrics) {
        return new DatabaseStats(List.copyOf(metrics));
    }

    public Metric get(MetricKey key) {
        return metrics.stream().filter(metric -> metric.key() == key).findFirst().orElseThrow();
    }

    /**
     * Measures metrics one by one, so that one failing query (a missing permission, a timeout) makes
     * only its own metrics unavailable.
     */
    public static final class Collector {

        private final Map<MetricKey, Metric> metrics = new EnumMap<>(MetricKey.class);

        /** Runs {@code measure}; if it throws, every key in {@code keys} is unavailable for {@code why}. */
        public Collector measure(List<MetricKey> keys, Measurement measure, Supplier<String> why) {
            try {
                for (Metric metric : measure.run()) {
                    metrics.put(metric.key(), metric);
                }
            } catch (Exception e) {
                keys.forEach(key -> metrics.put(key, Metric.unavailable(key, why.get())));
            }
            return this;
        }

        public Collector put(Metric metric) {
            metrics.put(metric.key(), metric);
            return this;
        }

        public DatabaseStats build() {
            return DatabaseStats.of(metrics.values());
        }
    }

    @FunctionalInterface
    public interface Measurement {
        List<Metric> run() throws Exception;
    }
}
