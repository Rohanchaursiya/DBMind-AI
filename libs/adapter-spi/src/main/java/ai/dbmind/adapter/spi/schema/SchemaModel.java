package ai.dbmind.adapter.spi.schema;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;

/**
 * Everything discovery found.
 *
 * @param truncated true when the database had more entities than the adapter's limit
 */
public record SchemaModel(List<SchemaEntity> entities, List<SchemaRelationship> relationships, boolean truncated) {

    public SchemaModel {
        entities = List.copyOf(entities);
        relationships = List.copyOf(relationships);
    }

    /** Sampled fields rarer than this are left out of the fingerprint (see {@link #fingerprint()}). */
    public static final double FINGERPRINT_MIN_FREQUENCY = 0.05;

    /**
     * A SHA-256 over the structure (not over estimates like row counts or sizes, which change all the
     * time). Equal fingerprints mean the structure did not change, so a new snapshot is not needed.
     * Independent of the order the adapter returned things in.
     *
     * <p>Fields inferred from a sample (they have a frequency) are random by nature: a field in 0.1%
     * of documents may or may not be in the next sample. Only fields present in at least 5% of the
     * sample, and only their dominant type, count, so sampling noise does not look like a change.
     */
    public String fingerprint() {
        var canonical = new StringBuilder();
        entities.stream().sorted(Comparator.comparing(SchemaEntity::ref)).forEach(entity -> {
            canonical.append("E|").append(entity.ref()).append('|').append(entity.kind()).append('\n');
            entity.fields().stream()
                    .filter(field -> field.frequency() == null || field.frequency() >= FINGERPRINT_MIN_FREQUENCY)
                    .forEach(field -> {
                        canonical.append("F|").append(field.name()).append('|').append(field.dataType());
                        if (field.frequency() == null) { // declared, not sampled: every detail counts
                            canonical.append('|').append(field.nullable()).append('|').append(field.primaryKey())
                                    .append('|').append(field.defaultValue());
                        }
                        canonical.append('\n');
                    });
            entity.indexes().stream().sorted(Comparator.comparing(SchemaIndex::name)).forEach(index -> canonical
                    .append("I|").append(index.name()).append('|').append(index.fields()).append('|')
                    .append(index.unique()).append('|').append(index.primary()).append('\n'));
        });
        relationships.stream()
                .map(r -> "R|" + r.from() + r.fromFields() + "->" + r.to() + r.toFields() + "|" + r.origin())
                .sorted()
                .forEach(line -> canonical.append(line).append('\n'));
        canonical.append("T|").append(truncated);
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(canonical.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
