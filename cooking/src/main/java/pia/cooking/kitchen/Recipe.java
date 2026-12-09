package pia.cooking.kitchen;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 레시피 정의 (recipes.yml). [공용 계약 — 필드를 바꾸려면 리드와 합의]
 *
 * @param id             레시피 ID (예: tomato_soup)
 * @param name           표시 이름
 * @param station        조리 도구 타입 ID (stations.yml 의 키, 예: pot)
 * @param ingredients    재료 아이템 ID → 개수. 순서 무관, 정확히 이 구성이어야 일치
 * @param mainIngredient 주재료 아이템 ID (등급 계산 가중치)
 * @param resultId       결과 아이템 ID
 * @param resultAmount   결과 개수
 * @param cookSeconds    기본 조리 시간(초). 숙련도 보정 전 값
 * @param masteryExp     요리 숙련도 경험치 (숙련도 플러그인이 CookCollectEvent 로 읽음)
 * @param islandExp      섬 경험치 (섬 플러그인이 CookCollectEvent 로 읽음)
 */
public record Recipe(
        String id,
        String name,
        String station,
        Map<String, Integer> ingredients,
        String mainIngredient,
        String resultId,
        int resultAmount,
        int cookSeconds,
        int masteryExp,
        int islandExp
) {
    public Recipe {
        // yml 순서를 유지 (레시피북 표시용)
        ingredients = Collections.unmodifiableMap(new LinkedHashMap<>(ingredients));
    }
}
