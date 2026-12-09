package pia.cooking.content;

import java.util.ArrayList;
import java.util.List;

/**
 * 레시피북 페이지 배치 계산 (Bukkit 타입 없음).
 * 한 줄(9칸)은 하나의 조리 도구에 속한다: 첫 칸은 도구 표시, 나머지 8칸은 레시피.
 * 한 페이지는 rowsPerPage 줄.
 */
public final class BookLayout {

    public static final int RECIPES_PER_ROW = 8;

    /** 한 줄: sectionIndex 번째 조리 도구의 레시피 [from, to). */
    public record Row(int section, int from, int to) {
    }

    private BookLayout() {
    }

    public static List<Row> rows(List<Integer> sectionSizes) {
        List<Row> rows = new ArrayList<>();
        for (int section = 0; section < sectionSizes.size(); section++) {
            int size = sectionSizes.get(section);
            for (int from = 0; from < size; from += RECIPES_PER_ROW) {
                rows.add(new Row(section, from, Math.min(size, from + RECIPES_PER_ROW)));
            }
        }
        return rows;
    }

    /** 페이지별 줄 목록. 줄이 없어도 빈 페이지 하나는 돌려준다. */
    public static List<List<Row>> pages(List<Integer> sectionSizes, int rowsPerPage) {
        List<Row> rows = rows(sectionSizes);
        List<List<Row>> pages = new ArrayList<>();
        for (int i = 0; i < rows.size(); i += rowsPerPage) {
            pages.add(List.copyOf(rows.subList(i, Math.min(rows.size(), i + rowsPerPage))));
        }
        if (pages.isEmpty()) {
            pages.add(List.of());
        }
        return pages;
    }
}
