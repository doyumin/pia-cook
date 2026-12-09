package pia.cooking.content;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 재료 칸의 아이템을 (ID, 등급) 별로 센 결과 (Bukkit 타입 없음).
 * 레시피 매칭은 ID 별 개수만, 등급 계산은 (ID, 등급, 개수) 를 쓴다.
 */
public final class Ingredients {

    /** 같은 ID·등급의 재료 묶음. */
    public record Entry(String id, int grade, int count) {
    }

    private final Map<String, Map<Integer, Integer>> tally = new LinkedHashMap<>();

    public Ingredients add(String id, int grade, int count) {
        if (id == null || count <= 0) {
            return this;
        }
        tally.computeIfAbsent(id, k -> new LinkedHashMap<>()).merge(Grade.clamp(grade), count, Integer::sum);
        return this;
    }

    public boolean isEmpty() {
        return tally.isEmpty();
    }

    /** 재료 ID → 총 개수. */
    public Map<String, Integer> counts() {
        Map<String, Integer> result = new LinkedHashMap<>();
        tally.forEach((id, byGrade) -> result.put(id, byGrade.values().stream().mapToInt(Integer::intValue).sum()));
        return result;
    }

    public List<Entry> entries() {
        List<Entry> result = new ArrayList<>();
        tally.forEach((id, byGrade) -> byGrade.forEach((grade, count) -> result.add(new Entry(id, grade, count))));
        return result;
    }
}
