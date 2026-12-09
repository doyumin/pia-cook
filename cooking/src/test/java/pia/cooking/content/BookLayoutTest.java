package pia.cooking.content;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BookLayoutTest {

    @Test
    void eachRowBelongsToOneSection() {
        List<BookLayout.Row> rows = BookLayout.rows(List.of(3, 9));
        assertEquals(List.of(
                new BookLayout.Row(0, 0, 3),
                new BookLayout.Row(1, 0, 8),
                new BookLayout.Row(1, 8, 9)), rows);
    }

    @Test
    void emptySectionTakesNoRow() {
        assertEquals(List.of(new BookLayout.Row(1, 0, 1)), BookLayout.rows(List.of(0, 1)));
    }

    @Test
    void rowsSplitIntoPages() {
        // 섹션 하나에 레시피 17개 → 줄 3개, 한 페이지 2줄 → 페이지 2개
        List<List<BookLayout.Row>> pages = BookLayout.pages(List.of(17), 2);
        assertEquals(2, pages.size());
        assertEquals(2, pages.get(0).size());
        assertEquals(1, pages.get(1).size());
        assertEquals(new BookLayout.Row(0, 16, 17), pages.get(1).get(0));
    }

    @Test
    void noRecipesStillGivesOneEmptyPage() {
        assertEquals(List.of(List.of()), BookLayout.pages(List.of(), 5));
    }
}
