package ai.dbmind.api.shared.pagination;

import ai.dbmind.api.shared.error.InvalidInputException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** Opaque, URL-safe cursor encoding, so clients cannot rely on what a cursor contains. */
public final class Cursors {

    private Cursors() {}

    public static String encode(String position) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(position.getBytes(StandardCharsets.UTF_8));
    }

    /** Returns the decoded position, or null when no cursor was given. */
    public static String decode(String cursor) {
        if (cursor == null || cursor.isBlank()) {
            return null;
        }
        try {
            return new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw new InvalidCursorException();
        }
    }

    static final class InvalidCursorException extends InvalidInputException {

        InvalidCursorException() {
            super("pagination.invalid_cursor", "The pagination cursor is not valid.");
        }
    }
}
