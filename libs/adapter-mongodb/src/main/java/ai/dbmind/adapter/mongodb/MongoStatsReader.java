package ai.dbmind.adapter.mongodb;

import static ai.dbmind.adapter.spi.stats.MetricKey.CACHE_HIT_RATIO;
import static ai.dbmind.adapter.spi.stats.MetricKey.CONNECTIONS;
import static ai.dbmind.adapter.spi.stats.MetricKey.DATABASE_SIZE;
import static ai.dbmind.adapter.spi.stats.MetricKey.ESTIMATED_ROWS;
import static ai.dbmind.adapter.spi.stats.MetricKey.INDEX_COUNT;
import static ai.dbmind.adapter.spi.stats.MetricKey.INDEX_SIZE;
import static ai.dbmind.adapter.spi.stats.MetricKey.UPTIME;

import ai.dbmind.adapter.spi.stats.DatabaseStats;
import ai.dbmind.adapter.spi.stats.Metric;
import com.mongodb.MongoCommandException;
import com.mongodb.client.MongoDatabase;
import java.util.ArrayList;
import java.util.List;
import org.bson.Document;

/** dbStats (the read role allows it) and serverStatus (needs clusterMonitor). Nothing is scanned. */
final class MongoStatsReader {

    static final String GRANT_CLUSTER_MONITOR =
            "Grant the clusterMonitor role to read server status (connections, uptime and cache).";
    private static final int UNAUTHORIZED = 13;

    private final MongoDatabase database;

    MongoStatsReader(MongoDatabase database) {
        this.database = database;
    }

    DatabaseStats read() {
        var collector = new DatabaseStats.Collector()
                .measure(List.of(DATABASE_SIZE, INDEX_SIZE, INDEX_COUNT, ESTIMATED_ROWS), this::databaseStats,
                        () -> "Database statistics could not be read (dbStats).");
        try {
            serverStatus(database.runCommand(new Document("serverStatus", 1))).forEach(collector::put);
        } catch (MongoCommandException e) {
            String reason = e.getErrorCode() == UNAUTHORIZED ? GRANT_CLUSTER_MONITOR
                    : "Server status could not be read: " + e.getErrorMessage();
            List.of(CONNECTIONS, UPTIME, CACHE_HIT_RATIO)
                    .forEach(key -> collector.put(Metric.unavailable(key, reason)));
        }
        return collector.build();
    }

    private List<Metric> databaseStats() {
        Document stats = database.runCommand(new Document("dbStats", 1).append("scale", 1));
        double storage = number(stats, "storageSize");
        double indexes = number(stats, "indexSize");
        // totalSize exists since MongoDB 4.4; it is storage plus indexes.
        double total = stats.containsKey("totalSize") ? number(stats, "totalSize") : storage + indexes;
        return List.of(Metric.available(DATABASE_SIZE, total), Metric.available(INDEX_SIZE, indexes),
                Metric.available(INDEX_COUNT, number(stats, "indexes")),
                Metric.available(ESTIMATED_ROWS, number(stats, "objects")));
    }

    static List<Metric> serverStatus(Document status) {
        var metrics = new ArrayList<Metric>();
        Document connections = status.get("connections", Document.class);
        metrics.add(connections == null
                ? Metric.unavailable(CONNECTIONS, "The server did not report connections.")
                : Metric.available(CONNECTIONS, number(connections, "current")));
        metrics.add(Metric.available(UPTIME, number(status, "uptime")));

        Document wiredTiger = status.get("wiredTiger", Document.class);
        Document cache = wiredTiger == null ? null : wiredTiger.get("cache", Document.class);
        if (cache == null) {
            metrics.add(Metric.notSupported(CACHE_HIT_RATIO, "Measured for the WiredTiger storage engine only."));
        } else {
            double requested = number(cache, "pages requested from the cache");
            double readIn = number(cache, "pages read into cache");
            metrics.add(requested == 0
                    ? Metric.unavailable(CACHE_HIT_RATIO, "No reads have been recorded since the server started.")
                    : Metric.available(CACHE_HIT_RATIO, Math.max(0, 1 - readIn / requested)));
        }
        return metrics;
    }

    private static double number(Document document, String key) {
        Object value = document.get(key);
        return value instanceof Number number ? number.doubleValue() : 0;
    }
}
