package ai.dbmind.collector.discovery;

import ai.dbmind.adapter.spi.AdapterRegistry;
import ai.dbmind.adapter.spi.ConnectionConfig;
import ai.dbmind.adapter.spi.DatabaseType;
import ai.dbmind.adapter.spi.DiscoveryException;
import ai.dbmind.adapter.spi.UnsupportedCapabilityException;
import ai.dbmind.adapter.spi.schema.SchemaDiff;
import ai.dbmind.adapter.spi.schema.SchemaModel;
import ai.dbmind.collector.discovery.RunQueue.ClaimedRun;
import ai.dbmind.collector.discovery.TargetDatabase.Target;
import ai.dbmind.core.crypto.SecretCodec;
import ai.dbmind.core.net.BlockedHostException;
import ai.dbmind.core.net.HostPolicy;
import java.net.UnknownHostException;
import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/** Executes one claimed discovery run from start to finish, recording success or a readable failure. */
@Component
class DiscoveryJob {

    private static final Logger log = LoggerFactory.getLogger(DiscoveryJob.class);

    private final RunQueue queue;
    private final TargetDatabase targets;
    private final ConnectionSecrets secrets;
    private final SnapshotStore snapshots;
    private final AdapterRegistry adapters;
    private final HostPolicy hostPolicy;
    private final TransactionTemplate transaction;
    private final Clock clock;

    DiscoveryJob(RunQueue queue, TargetDatabase targets, ConnectionSecrets secrets, SnapshotStore snapshots,
            AdapterRegistry adapters, HostPolicy hostPolicy, TransactionTemplate transaction, Clock clock) {
        this.queue = queue;
        this.targets = targets;
        this.secrets = secrets;
        this.snapshots = snapshots;
        this.adapters = adapters;
        this.hostPolicy = hostPolicy;
        this.transaction = transaction;
        this.clock = clock;
    }

    void run(ClaimedRun run) {
        Target target = targets.find(run.connectionId()).orElse(null);
        if (target == null) {
            queue.fail(run.id(), "The connection was deleted.", clock.instant());
            return;
        }
        SecretCodec.Secret secret = null;
        try {
            secret = secrets.open(target.id(), target.sealedSecret());
            checkHosts(target, secret);
            SchemaModel model = adapters.get(DatabaseType.valueOf(target.type())).discoverSchema(configFor(target, secret));
            record(run, model);
            log.info("Discovery {} for connection {} found {} entities", run.id(), run.connectionId(),
                    model.entities().size());
        } catch (BlockedHostException e) {
            fail(run, e.getMessage(), secret);
        } catch (UnknownHostException e) {
            fail(run, "Unknown host: " + e.getMessage(), secret);
        } catch (UnsupportedCapabilityException e) {
            fail(run, "Discovery is not available for this database type yet.", secret);
        } catch (DiscoveryException e) {
            fail(run, e.getMessage(), secret);
        } catch (RuntimeException e) {
            log.error("Discovery {} failed unexpectedly", run.id(), e);
            fail(run, "Discovery failed unexpectedly. Try again later.", secret);
        }
    }

    private void record(ClaimedRun run, SchemaModel model) {
        String fingerprint = model.fingerprint();
        transaction.executeWithoutResult(status -> {
            var latest = snapshots.latest(run.connectionId());
            boolean changed = latest.map(previous -> !previous.fingerprint().equals(fingerprint)).orElse(true);
            UUID snapshotId;
            if (!changed) {
                snapshotId = latest.get().snapshotId();
            } else {
                Instant now = clock.instant();
                snapshotId = snapshots.save(run.connectionId(), model, fingerprint, now);
                // The first snapshot is the baseline; later ones record what changed since the previous.
                latest.ifPresent(previous -> snapshots.saveChanges(run.connectionId(), snapshotId,
                        previous.snapshotId(), SchemaDiff.between(snapshots.load(previous.snapshotId()), model), now));
            }
            queue.succeed(run.id(), snapshotId, model.entities().size(), changed, clock.instant());
        });
    }

    private void fail(ClaimedRun run, String message, SecretCodec.Secret secret) {
        queue.fail(run.id(), scrub(message, secret), clock.instant());
    }

    private void checkHosts(Target target, SecretCodec.Secret secret) throws UnknownHostException {
        if (secret.kind() == SecretCodec.Kind.CONNECTION_STRING) {
            String uri = secret.value();
            boolean srv = uri.startsWith("mongodb+srv://");
            String afterScheme = uri.substring(uri.indexOf("://") + 3);
            String authority = afterScheme.split("[/?]", 2)[0];
            String hosts = authority.contains("@") ? authority.substring(authority.lastIndexOf('@') + 1) : authority;
            hostPolicy.check(Arrays.asList(hosts.split(",")), srv);
        } else {
            hostPolicy.check(List.of(target.host()), false);
        }
    }

    private static ConnectionConfig configFor(Target target, SecretCodec.Secret secret) {
        return secret.kind() == SecretCodec.Kind.CONNECTION_STRING
                ? new ConnectionConfig(DatabaseType.MONGODB, null, 0, target.databaseName(), null, null, target.tls(),
                        secret.value())
                : new ConnectionConfig(DatabaseType.valueOf(target.type()), target.host(), target.port(),
                        target.databaseName(), target.username(), secret.value().toCharArray(), target.tls(), null);
    }

    /** Driver messages should not contain secrets; make sure of it. */
    private static String scrub(String message, SecretCodec.Secret secret) {
        String scrubbed = message == null ? "Discovery failed." : message;
        if (secret != null) {
            scrubbed = scrubbed.replace(secret.value(), "****");
        }
        scrubbed = scrubbed.replaceAll("(mongodb(?:\\+srv)?://[^:@/\\s]*):[^@/\\s]*@", "$1:****@");
        return scrubbed.length() > 500 ? scrubbed.substring(0, 500) + "…" : scrubbed;
    }
}
