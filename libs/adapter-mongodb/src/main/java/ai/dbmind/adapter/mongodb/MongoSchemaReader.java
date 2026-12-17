package ai.dbmind.adapter.mongodb;

import ai.dbmind.adapter.spi.schema.EntityKind;
import ai.dbmind.adapter.spi.schema.EntityRef;
import ai.dbmind.adapter.spi.schema.RelationshipOrigin;
import ai.dbmind.adapter.spi.schema.SchemaEntity;
import ai.dbmind.adapter.spi.schema.SchemaField;
import ai.dbmind.adapter.spi.schema.SchemaIndex;
import ai.dbmind.adapter.spi.schema.SchemaModel;
import ai.dbmind.adapter.spi.schema.SchemaRelationship;
import com.mongodb.MongoException;
import com.mongodb.client.MongoDatabase;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import org.bson.BsonType;
import org.bson.Document;
import org.bson.types.ObjectId;

/**
 * Infers the structure of a MongoDB database. Collections have no declared schema, so each one is
 * described from a random sample of its documents ({@code $sample}): every field path seen, the types
 * it held, and how often it appears. Relationships are guessed from ObjectId fields named after
 * another collection and checked against that collection's {@code _id}s; they are always marked
 * INFERRED, with a confidence.
 */
final class MongoSchemaReader {

    static final int SAMPLE_SIZE = 1_000;
    static final int MAX_COLLECTIONS = 10_000;
    /** Guards against documents with dynamic keys (e.g. a map keyed by user id) exploding the field list. */
    static final int MAX_FIELDS_PER_COLLECTION = 1_000;
    static final int MAX_DEPTH = 10;
    /** ObjectIds kept per field to verify inferred references. */
    static final int REFERENCE_PROBE = 50;
    /** Below this share of matching ids, a name-based guess is dropped. */
    static final double MIN_CONFIDENCE = 0.5;

    private static final long QUERY_TIMEOUT_MS = 30_000;

    private final MongoDatabase database;

    MongoSchemaReader(MongoDatabase database) {
        this.database = database;
    }

    SchemaModel read() {
        List<Document> collections = new ArrayList<>();
        database.listCollections().into(collections);
        collections.removeIf(info -> info.getString("name").startsWith("system."));
        collections.sort(Comparator.comparing(info -> info.getString("name")));
        boolean truncated = collections.size() > MAX_COLLECTIONS;
        if (truncated) {
            collections = collections.subList(0, MAX_COLLECTIONS);
        }

        List<SchemaEntity> entities = new ArrayList<>();
        Map<String, Shape> shapes = new HashMap<>();
        for (Document info : collections) {
            String name = info.getString("name");
            boolean view = "view".equals(info.getString("type"));
            Shape shape = view ? Shape.EMPTY : sample(name);
            shapes.put(name, shape);
            entities.add(new SchemaEntity(new EntityRef(database.getName(), name),
                    view ? EntityKind.VIEW : EntityKind.COLLECTION,
                    view ? null : estimatedCount(name), view ? null : totalSize(name), null,
                    shape.fields(), view ? List.of() : indexes(name)));
        }
        List<SchemaRelationship> relationships = inferReferences(shapes);
        return new SchemaModel(entities, relationships, truncated);
    }

    // --- sampling -------------------------------------------------------------------------------

    /** What the sample says about a collection's documents. */
    private record Shape(List<SchemaField> fields, Map<String, Set<ObjectId>> objectIdSamples) {

        static final Shape EMPTY = new Shape(List.of(), Map.of());
    }

    /** Per field path: in how many documents it occurred, and how often with each type. */
    private static final class FieldStats {

        int documents;
        final Map<String, Integer> types = new LinkedHashMap<>();
        final Set<ObjectId> objectIds = new LinkedHashSet<>();
    }

    private Shape sample(String collection) {
        List<Document> documents = new ArrayList<>();
        database.getCollection(collection)
                .aggregate(List.of(new Document("$sample", new Document("size", SAMPLE_SIZE))))
                .maxTime(QUERY_TIMEOUT_MS, TimeUnit.MILLISECONDS)
                .into(documents);
        Map<String, FieldStats> stats = new LinkedHashMap<>();
        for (Document document : documents) {
            Set<String> seenInDocument = new HashSet<>();
            walk(document, "", 0, stats, seenInDocument);
            seenInDocument.forEach(path -> stats.get(path).documents++);
        }

        int total = Math.max(documents.size(), 1);
        List<SchemaField> fields = new ArrayList<>();
        Map<String, Set<ObjectId>> objectIds = new HashMap<>();
        stats.forEach((path, field) -> {
            List<String> types = field.types.entrySet().stream()
                    .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                    .map(Map.Entry::getKey)
                    .toList();
            double frequency = (double) field.documents / total;
            boolean nullable = frequency < 1.0 || types.contains("null");
            String dominant = types.stream().filter(type -> !type.equals("null")).findFirst().orElse("null");
            fields.add(new SchemaField(path, dominant, nullable, null, path.equals("_id"), null, types,
                    Math.round(frequency * 1000) / 1000.0));
            if (!field.objectIds.isEmpty()) {
                objectIds.put(path, field.objectIds);
            }
        });
        // _id first, then by path, so the field order is stable from one run to the next.
        fields.sort(Comparator.comparing((SchemaField f) -> !f.name().equals("_id")).thenComparing(SchemaField::name));
        return new Shape(fields, objectIds);
    }

    private static void walk(Document document, String prefix, int depth, Map<String, FieldStats> stats,
            Set<String> seenInDocument) {
        for (Map.Entry<String, Object> entry : document.entrySet()) {
            String path = prefix.isEmpty() ? entry.getKey() : prefix + "." + entry.getKey();
            if (!stats.containsKey(path) && stats.size() >= MAX_FIELDS_PER_COLLECTION) {
                continue;
            }
            record(path, entry.getValue(), depth, stats, seenInDocument);
        }
    }

    private static void record(String path, Object value, int depth, Map<String, FieldStats> stats,
            Set<String> seenInDocument) {
        FieldStats field = stats.computeIfAbsent(path, k -> new FieldStats());
        seenInDocument.add(path);
        field.types.merge(typeName(value), 1, Integer::sum);
        if (value instanceof ObjectId id && field.objectIds.size() < REFERENCE_PROBE) {
            field.objectIds.add(id);
        }
        if (depth >= MAX_DEPTH) {
            return;
        }
        if (value instanceof Document nested) {
            walk(nested, path, depth + 1, stats, seenInDocument);
        } else if (value instanceof List<?> array) {
            // Array elements share the array's path: "items.sku" is the sku of any element, as in queries.
            for (Object element : array) {
                if (element instanceof Document nested) {
                    walk(nested, path, depth + 1, stats, seenInDocument);
                }
            }
        }
    }

    private static String typeName(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof List<?>) {
            return "array";
        }
        if (value instanceof Document) {
            return "object";
        }
        BsonType type = bsonType(value);
        return type == null ? value.getClass().getSimpleName().toLowerCase(Locale.ROOT) : switch (type) {
            case STRING -> "string";
            case INT32 -> "int";
            case INT64 -> "long";
            case DOUBLE -> "double";
            case DECIMAL128 -> "decimal";
            case BOOLEAN -> "bool";
            case DATE_TIME -> "date";
            case OBJECT_ID -> "objectId";
            case BINARY -> "binData";
            case TIMESTAMP -> "timestamp";
            case REGULAR_EXPRESSION -> "regex";
            default -> type.name().toLowerCase(Locale.ROOT);
        };
    }

    private static BsonType bsonType(Object value) {
        return switch (value) {
            case String s -> BsonType.STRING;
            case Integer i -> BsonType.INT32;
            case Long l -> BsonType.INT64;
            case Double d -> BsonType.DOUBLE;
            case org.bson.types.Decimal128 d -> BsonType.DECIMAL128;
            case Boolean b -> BsonType.BOOLEAN;
            case java.util.Date d -> BsonType.DATE_TIME;
            case ObjectId o -> BsonType.OBJECT_ID;
            case org.bson.types.Binary b -> BsonType.BINARY;
            case org.bson.BsonTimestamp t -> BsonType.TIMESTAMP;
            case java.util.regex.Pattern p -> BsonType.REGULAR_EXPRESSION;
            default -> null;
        };
    }

    // --- collection details ---------------------------------------------------------------------

    private Long estimatedCount(String collection) {
        try {
            return database.getCollection(collection).estimatedDocumentCount();
        } catch (MongoException e) {
            return null;
        }
    }

    private Long totalSize(String collection) {
        try {
            Document stats = database.getCollection(collection)
                    .aggregate(List.of(new Document("$collStats", new Document("storageStats", new Document()))))
                    .first();
            if (stats == null) {
                return null;
            }
            Number size = stats.get("storageStats", Document.class).get("totalSize", Number.class);
            return size == null ? null : size.longValue();
        } catch (MongoException | NullPointerException e) {
            return null; // not allowed or not supported (e.g. some managed services); shown as unknown
        }
    }

    private List<SchemaIndex> indexes(String collection) {
        List<SchemaIndex> indexes = new ArrayList<>();
        for (Document index : database.getCollection(collection).listIndexes()) {
            Document key = index.get("key", Document.class);
            String name = index.getString("name");
            indexes.add(new SchemaIndex(name, new ArrayList<>(key.keySet()),
                    Boolean.TRUE.equals(index.getBoolean("unique")) || name.equals("_id_"), name.equals("_id_"),
                    method(key), key.toJson()));
        }
        return indexes;
    }

    private static String method(Document key) {
        for (Object direction : key.values()) {
            if (direction instanceof String special) {
                return special; // text, 2dsphere, hashed, ...
            }
        }
        return "btree";
    }

    // --- inferred references ----------------------------------------------------------------------

    /**
     * A field such as {@code userId} or {@code customer_id} holding ObjectIds probably refers to the
     * {@code users} / {@code customers} collection. The guess is kept only when most sampled ids exist
     * there; the share that does becomes the confidence.
     */
    private List<SchemaRelationship> inferReferences(Map<String, Shape> shapes) {
        Map<String, String> collectionsByStem = new HashMap<>();
        shapes.keySet().forEach(name -> collectionsByStem.putIfAbsent(stem(name), name));

        List<SchemaRelationship> relationships = new ArrayList<>();
        for (Map.Entry<String, Shape> source : shapes.entrySet()) {
            for (Map.Entry<String, Set<ObjectId>> field : source.getValue().objectIdSamples().entrySet()) {
                String path = field.getKey();
                if (path.equals("_id") || path.endsWith("._id")) {
                    continue;
                }
                String target = collectionsByStem.get(stem(referenceName(path)));
                if (target == null || field.getValue().isEmpty()) {
                    continue;
                }
                double confidence = shareExisting(target, field.getValue());
                if (confidence >= MIN_CONFIDENCE) {
                    relationships.add(new SchemaRelationship(
                            new EntityRef(database.getName(), source.getKey()), List.of(path),
                            new EntityRef(database.getName(), target), List.of("_id"),
                            RelationshipOrigin.INFERRED, null,
                            Math.round(confidence * 100) / 100.0));
                }
            }
        }
        relationships.sort(Comparator.comparing((SchemaRelationship r) -> r.from().name())
                .thenComparing(r -> r.fromFields().getFirst()));
        return relationships;
    }

    private double shareExisting(String collection, Set<ObjectId> ids) {
        long found = database.getCollection(collection)
                .countDocuments(new Document("_id", new Document("$in", new ArrayList<>(ids))));
        return (double) found / ids.size();
    }

    /** {@code userId}, {@code user_id}, {@code author.userId} → {@code user}. */
    static String referenceName(String path) {
        String leaf = path.substring(path.lastIndexOf('.') + 1);
        return leaf.replaceAll("(?i)_?ids?$", "");
    }

    /** Lower-cased and singular, so {@code users}, {@code Users} and {@code user} all match. */
    static String stem(String name) {
        String lower = name.toLowerCase(Locale.ROOT).replace("_", "");
        if (lower.endsWith("ies") && lower.length() > 3) {
            return lower.substring(0, lower.length() - 3) + "y";
        }
        if (lower.endsWith("ses") || lower.endsWith("xes")) {
            return lower.substring(0, lower.length() - 2);
        }
        return lower.endsWith("s") && lower.length() > 1 ? lower.substring(0, lower.length() - 1) : lower;
    }
}
