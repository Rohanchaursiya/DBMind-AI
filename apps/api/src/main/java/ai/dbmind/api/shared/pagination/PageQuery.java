package ai.dbmind.api.shared.pagination;

/**
 * A request for one page. {@code cursor} is the decoded position after which to continue,
 * or null for the first page.
 */
public record PageQuery(int limit, String cursor) {

    public static final int DEFAULT_LIMIT = 25;
    public static final int MAX_LIMIT = 100;

    public PageQuery {
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new IllegalArgumentException("limit must be between 1 and " + MAX_LIMIT);
        }
    }

    /** Builds a query from raw request parameters, applying defaults and decoding the cursor. */
    public static PageQuery of(Integer limit, String encodedCursor) {
        int size = limit == null ? DEFAULT_LIMIT : Math.clamp(limit, 1, MAX_LIMIT);
        return new PageQuery(size, Cursors.decode(encodedCursor));
    }

    /** Repositories fetch one extra row to know whether another page exists. */
    public int fetchSize() {
        return limit + 1;
    }
}
