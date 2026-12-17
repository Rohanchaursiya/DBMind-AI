package ai.dbmind.api.shared.pagination;

import java.util.List;
import java.util.function.Function;

/**
 * One page of results.
 *
 * @param nextCursor encoded cursor for the next page, or null on the last page
 */
public record CursorPage<T>(List<T> items, String nextCursor) {

    public CursorPage {
        items = List.copyOf(items);
    }

    /**
     * Builds a page from rows fetched with {@link PageQuery#fetchSize()}.
     *
     * @param positionOf extracts the keyset position (e.g. the id) of a row
     */
    public static <T> CursorPage<T> from(List<T> rows, PageQuery query, Function<T, String> positionOf) {
        if (rows.size() <= query.limit()) {
            return new CursorPage<>(rows, null);
        }
        List<T> page = rows.subList(0, query.limit());
        return new CursorPage<>(page, Cursors.encode(positionOf.apply(page.getLast())));
    }

    public <R> CursorPage<R> map(Function<T, R> mapper) {
        return new CursorPage<>(items.stream().map(mapper).toList(), nextCursor);
    }

    public boolean hasNext() {
        return nextCursor != null;
    }
}
