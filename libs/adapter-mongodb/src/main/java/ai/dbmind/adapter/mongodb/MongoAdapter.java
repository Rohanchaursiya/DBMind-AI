package ai.dbmind.adapter.mongodb;

import ai.dbmind.adapter.spi.Capability;
import ai.dbmind.adapter.spi.ConnectionConfig;
import ai.dbmind.adapter.spi.ConnectionTestResult;
import ai.dbmind.adapter.spi.DatabaseAdapter;
import ai.dbmind.adapter.spi.DatabaseType;
import ai.dbmind.adapter.spi.DiscoveryException;
import ai.dbmind.adapter.spi.schema.SchemaModel;
import ai.dbmind.adapter.spi.stats.DatabaseStats;
import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.MongoCredential;
import com.mongodb.MongoException;
import com.mongodb.ReadPreference;
import com.mongodb.ServerAddress;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import org.bson.Document;

public class MongoAdapter implements DatabaseAdapter {

    private static final Set<String> WRITE_ACTIONS = Set.of("insert", "update", "remove", "dropCollection",
            "dropDatabase", "createIndex", "dropIndex");

    @Override
    public DatabaseType type() {
        return DatabaseType.MONGODB;
    }

    @Override
    public ConnectionTestResult testConnection(ConnectionConfig config) {
        try (MongoClient client = open(config)) {
            var db = client.getDatabase(config.database());
            db.runCommand(new Document("ping", 1));

            String version = db.runCommand(new Document("buildInfo", 1)).getString("version");
            var capabilities = EnumSet.of(Capability.TEST_CONNECTION, Capability.DISCOVER_SCHEMA,
                    Capability.INDEXES, Capability.DATABASE_STATS, Capability.EXECUTION_PLAN,
                    Capability.READ_ONLY_QUERY);
            var warnings = new ArrayList<String>();

            Set<String> clusterActions = new HashSet<>();
            Set<String> dbActions = new HashSet<>();
            collectPrivileges(db.runCommand(new Document("connectionStatus", 1).append("showPrivileges", true)),
                    config.database(), clusterActions, dbActions);

            if (clusterActions.contains("serverStatus") && clusterActions.contains("inprog")) {
                capabilities.add(Capability.ACTIVE_CONNECTIONS);
                capabilities.add(Capability.QUERY_STATS);
            } else {
                warnings.add("Grant the clusterMonitor role to see server status and running operations.");
            }

            if (dbActions.stream().anyMatch(WRITE_ACTIONS::contains)) {
                warnings.add("This account can modify data. DBMind only reads, but a read-only account is recommended.");
            }

            return new ConnectionTestResult(true, version, capabilities, List.copyOf(warnings), null);
        } catch (MongoException e) {
            return ConnectionTestResult.failed("[%d] %s".formatted(e.getCode(), e.getMessage()));
        }
    }

    /** Reads collections and infers their documents' shape from a sample. Reads no more than the sample. */
    @Override
    public SchemaModel discoverSchema(ConnectionConfig config) {
        try (MongoClient client = open(config)) {
            return new MongoSchemaReader(client.getDatabase(config.database())).read();
        } catch (MongoException e) {
            throw new DiscoveryException("[%d] %s".formatted(e.getCode(), e.getMessage()), e);
        }
    }

    @Override
    public DatabaseStats collectStats(ConnectionConfig config) {
        try (MongoClient client = open(config)) {
            var database = client.getDatabase(config.database());
            database.runCommand(new Document("ping", 1)); // unreachable is an error, not a set of unavailable metrics
            return new MongoStatsReader(database).read();
        } catch (MongoException e) {
            throw new DiscoveryException("[%d] %s".formatted(e.getCode(), e.getMessage()), e);
        }
    }

    @SuppressWarnings("unchecked")
    private static void collectPrivileges(Document status, String database,
            Set<String> clusterActions, Set<String> dbActions) {
        var authInfo = status.get("authInfo", Document.class);
        if (authInfo == null) {
            return;
        }
        var privileges = (List<Document>) authInfo.get("authenticatedUserPrivileges", List.class);
        if (privileges == null) {
            // Auth disabled: the connection can do anything.
            dbActions.addAll(WRITE_ACTIONS);
            return;
        }
        for (Document privilege : privileges) {
            var resource = privilege.get("resource", Document.class);
            var actions = (List<String>) privilege.get("actions", List.class);
            if (resource == null || actions == null) {
                continue;
            }
            if (Boolean.TRUE.equals(resource.getBoolean("cluster"))) {
                clusterActions.addAll(actions);
            } else {
                String resourceDb = resource.getString("db");
                if (resourceDb != null && (resourceDb.isEmpty() || resourceDb.equals(database))) {
                    dbActions.addAll(actions);
                }
            }
        }
    }

    static MongoClient open(ConnectionConfig config) {
        var builder = MongoClientSettings.builder()
                .applicationName("DBMind AI")
                .readPreference(ReadPreference.secondaryPreferred())
                .applyToClusterSettings(c -> c.serverSelectionTimeout(10, TimeUnit.SECONDS))
                .applyToSocketSettings(s -> s.connectTimeout(10, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS))
                .applyToSslSettings(s -> s.enabled(config.tls()));

        if (config.uri() != null && !config.uri().isBlank()) {
            builder.applyConnectionString(new ConnectionString(config.uri()));
        } else {
            builder.applyToClusterSettings(c -> c.hosts(List.of(new ServerAddress(config.host(), config.port()))));
            if (config.username() != null) {
                builder.credential(MongoCredential.createCredential(config.username(), "admin",
                        config.password() == null ? new char[0] : config.password()));
            }
        }
        return MongoClients.create(builder.build());
    }
}
