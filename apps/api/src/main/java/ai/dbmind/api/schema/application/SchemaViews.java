package ai.dbmind.api.schema.application;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Read models of a snapshot, shaped for the explorer rather than for storage. */
public final class SchemaViews {

    private SchemaViews() {}

    public record Snapshot(UUID id, Instant discoveredAt, int entityCount, int relationshipCount, boolean truncated) {}

    /** @param snapshot absent before the first discovery */
    public record Summary(Optional<Snapshot> snapshot, ChangeCounts recentChanges) {}

    public record ChangeCounts(Instant since, int total, int breaking) {}

    public record Entity(UUID id, String schema, String name, String kind, Long estimatedRows, Long sizeBytes,
            int fieldCount, String comment) {}

    public record Field(String name, String dataType, boolean nullable, boolean primaryKey, String defaultValue,
            String comment, List<String> observedTypes, Double frequency) {}

    public record Index(String name, List<String> fields, boolean unique, boolean primary, String method,
            String definition) {}

    public record EntityRef(UUID id, String schema, String name) {}

    /** A relationship seen from one entity: its own fields, and the entity and fields on the far side. */
    public record Relation(UUID id, List<String> fields, EntityRef other, List<String> otherFields, String origin,
            String name, Double confidence) {}

    public record EntityDetail(Entity entity, List<Field> fields, List<Index> indexes, List<Relation> references,
            List<Relation> referencedBy) {}

    public record Node(UUID id, String schema, String name, String kind, int fieldCount, List<String> keyFields) {}

    public record Edge(UUID id, UUID source, UUID target, List<String> sourceFields, List<String> targetFields,
            String origin, String name, Double confidence) {}

    public record Graph(List<Node> nodes, List<Edge> edges, boolean truncated) {}

    /** @param entityId the entity in the latest snapshot, or null when it no longer exists */
    public record Change(UUID id, Instant detectedAt, UUID snapshotId, String type, String schema, String entity,
            UUID entityId, String item, String before, String after, boolean breaking, int position) {}
}
