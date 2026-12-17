package ai.dbmind.api.shared.pagination;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.dbmind.api.shared.error.InvalidInputException;
import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class CursorPageTest {

    @Test
    void lastPageHasNoCursor() {
        var page = CursorPage.from(List.of("a", "b"), PageQuery.of(2, null), Function.identity());

        assertThat(page.items()).containsExactly("a", "b");
        assertThat(page.hasNext()).isFalse();
    }

    @Test
    void extraRowMeansAnotherPageStartingAfterTheLastItem() {
        var page = CursorPage.from(List.of("a", "b", "c"), PageQuery.of(2, null), Function.identity());

        assertThat(page.items()).containsExactly("a", "b");
        assertThat(PageQuery.of(2, page.nextCursor()).cursor()).isEqualTo("b");
    }

    @Test
    void limitIsDefaultedAndClamped() {
        assertThat(PageQuery.of(null, null).limit()).isEqualTo(PageQuery.DEFAULT_LIMIT);
        assertThat(PageQuery.of(1_000, null).limit()).isEqualTo(PageQuery.MAX_LIMIT);
        assertThat(PageQuery.of(0, null).limit()).isEqualTo(1);
        assertThat(PageQuery.of(10, null).fetchSize()).isEqualTo(11);
    }

    @Test
    void malformedCursorIsAnInputError() {
        assertThatThrownBy(() -> PageQuery.of(10, "%%%"))
                .isInstanceOf(InvalidInputException.class)
                .extracting("code").isEqualTo("pagination.invalid_cursor");
    }
}
