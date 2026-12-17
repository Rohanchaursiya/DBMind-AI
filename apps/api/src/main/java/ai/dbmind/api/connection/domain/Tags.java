package ai.dbmind.api.connection.domain;

import ai.dbmind.api.shared.error.InvalidInputException;
import java.util.LinkedHashSet;
import java.util.List;

/** Free-form labels: trimmed, without duplicates, at most 10 of at most 30 characters. */
public record Tags(List<String> values) {

    public static final int MAX_TAGS = 10;
    public static final int MAX_LENGTH = 30;

    public Tags {
        var unique = new LinkedHashSet<String>();
        for (String raw : values == null ? List.<String>of() : values) {
            String tag = raw == null ? "" : raw.strip();
            if (tag.isEmpty() || tag.length() > MAX_LENGTH) {
                throw new InvalidInputException("connection.invalid_tag",
                        "Tags must be 1 to %d characters.".formatted(MAX_LENGTH));
            }
            unique.add(tag);
        }
        if (unique.size() > MAX_TAGS) {
            throw new InvalidInputException("connection.too_many_tags", "Use at most %d tags.".formatted(MAX_TAGS));
        }
        values = List.copyOf(unique);
    }

    public static Tags of(List<String> values) {
        return new Tags(values);
    }
}
