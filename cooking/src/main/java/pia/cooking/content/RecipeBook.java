package pia.cooking.content;

import pia.cooking.kitchen.Recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * 검증을 통과한 레시피 모음과 매칭 (Bukkit 타입 없음).
 * 조리 도구 ID + 재료 구성(ID → 개수)이 정확히 같을 때만 일치한다.
 */
public final class RecipeBook {

    public static final RecipeBook EMPTY = new RecipeBook(List.of());

    private final List<Recipe> recipes;
    private final Map<String, Recipe> byId = new LinkedHashMap<>();
    private final Map<String, Map<Map<String, Integer>, Recipe>> byStation = new LinkedHashMap<>();

    private RecipeBook(List<Recipe> accepted) {
        this.recipes = List.copyOf(accepted);
        for (Recipe recipe : recipes) {
            byId.put(recipe.id(), recipe);
            byStation.computeIfAbsent(recipe.station(), k -> new HashMap<>()).put(recipe.ingredients(), recipe);
        }
    }

    /**
     * 후보 레시피를 검증해서 통과한 것만 모은다. 문제가 있는 레시피는 warn 으로 한국어 경고를 남기고 건너뛴다.
     *
     * @param stationIds 유효한 조리 도구 ID. 비어 있으면 도구 ID 검증을 건너뛴다
     * @param itemKnown  재료/결과 아이템 ID 가 존재하는지
     */
    public static RecipeBook build(List<Recipe> candidates, Set<String> stationIds,
                                   Predicate<String> itemKnown, Predicate<String> resultKnown,
                                   Consumer<String> warn) {
        List<Recipe> accepted = new ArrayList<>();
        Map<String, Recipe> ids = new HashMap<>();
        Map<String, Map<Map<String, Integer>, Recipe>> sets = new HashMap<>();

        for (Recipe recipe : candidates) {
            String problem = problem(recipe, stationIds, itemKnown, resultKnown);
            if (problem == null && ids.containsKey(recipe.id())) {
                problem = "레시피 ID 가 이미 사용 중입니다";
            }
            if (problem == null) {
                Recipe same = sets.getOrDefault(recipe.station(), Map.of()).get(recipe.ingredients());
                if (same != null) {
                    problem = "조리 도구 '" + recipe.station() + "' 에서 레시피 '" + same.id() + "' 와 재료 구성이 같습니다";
                }
            }
            if (problem != null) {
                warn.accept("레시피 '" + recipe.id() + "' 을(를) 건너뜁니다: " + problem);
                continue;
            }
            accepted.add(recipe);
            ids.put(recipe.id(), recipe);
            sets.computeIfAbsent(recipe.station(), k -> new HashMap<>()).put(recipe.ingredients(), recipe);
        }
        return new RecipeBook(accepted);
    }

    private static String problem(Recipe recipe, Set<String> stationIds,
                                  Predicate<String> itemKnown, Predicate<String> resultKnown) {
        if (recipe.id() == null || !recipe.id().matches("[a-z0-9_]+")) {
            return "ID 는 영문 소문자, 숫자, _ 만 쓸 수 있습니다";
        }
        if (recipe.name() == null || recipe.name().isBlank()) {
            return "이름이 비어 있습니다";
        }
        if (recipe.station() == null || recipe.station().isBlank()) {
            return "조리 도구(station)가 없습니다";
        }
        if (!stationIds.isEmpty() && !stationIds.contains(recipe.station())) {
            return "알 수 없는 조리 도구 '" + recipe.station() + "'";
        }
        if (recipe.ingredients().isEmpty()) {
            return "재료가 하나도 없습니다";
        }
        for (Map.Entry<String, Integer> ingredient : recipe.ingredients().entrySet()) {
            if (ingredient.getValue() == null || ingredient.getValue() < 1) {
                return "재료 '" + ingredient.getKey() + "' 의 개수는 1 이상이어야 합니다";
            }
            if (!itemKnown.test(ingredient.getKey())) {
                return "알 수 없는 재료 '" + ingredient.getKey() + "'";
            }
        }
        if (recipe.mainIngredient() == null || !recipe.ingredients().containsKey(recipe.mainIngredient())) {
            return "주재료 '" + recipe.mainIngredient() + "' 이(가) 재료 목록에 없습니다";
        }
        if (recipe.resultId() == null || !resultKnown.test(recipe.resultId())) {
            return "알 수 없는 결과 아이템 '" + recipe.resultId() + "'";
        }
        if (recipe.resultAmount() < 1 || recipe.resultAmount() > 64) {
            return "결과 개수는 1~64 여야 합니다";
        }
        if (recipe.cookSeconds() < 1) {
            return "조리 시간은 1초 이상이어야 합니다";
        }
        if (recipe.masteryExp() < 0 || recipe.islandExp() < 0) {
            return "경험치는 0 이상이어야 합니다";
        }
        return null;
    }

    /**
     * 주재료 기본값: 개수가 가장 많은 재료. 같으면 먼저 적힌(맵 순서가 앞인) 재료.
     * Recipe 는 Map.copyOf 로 순서를 잃으므로 레시피를 만들기 전에 순서가 있는 맵으로 계산해야 한다.
     */
    public static String defaultMainIngredient(Map<String, Integer> orderedIngredients) {
        String best = null;
        int bestCount = Integer.MIN_VALUE;
        for (Map.Entry<String, Integer> entry : orderedIngredients.entrySet()) {
            if (entry.getValue() != null && entry.getValue() > bestCount) {
                best = entry.getKey();
                bestCount = entry.getValue();
            }
        }
        return best;
    }

    public Optional<Recipe> match(String stationId, Map<String, Integer> ingredientCounts) {
        return Optional.ofNullable(byStation.getOrDefault(stationId, Map.of()).get(ingredientCounts));
    }

    public Optional<Recipe> byId(String recipeId) {
        return Optional.ofNullable(byId.get(recipeId));
    }

    public List<Recipe> all() {
        return recipes;
    }

    /** 조리 도구 ID → 레시피들 (적힌 순서 유지). */
    public Map<String, List<Recipe>> groupedByStation() {
        Map<String, List<Recipe>> grouped = new LinkedHashMap<>();
        for (Recipe recipe : recipes) {
            grouped.computeIfAbsent(recipe.station(), k -> new ArrayList<>()).add(recipe);
        }
        grouped.replaceAll((k, v) -> Collections.unmodifiableList(v));
        return Collections.unmodifiableMap(grouped);
    }
}
