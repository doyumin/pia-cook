package pia.cooking.content;

import org.junit.jupiter.api.Test;
import pia.cooking.kitchen.Recipe;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecipeBookTest {

    private final List<String> warnings = new ArrayList<>();

    private static Recipe recipe(String id, String station, Map<String, Integer> ingredients) {
        return new Recipe(id, "이름 " + id, station, ingredients, RecipeBook.defaultMainIngredient(ingredients),
                "food:" + id, 1, 10, 0, 0);
    }

    private static Map<String, Integer> ing(Object... pairs) {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put((String) pairs[i], (Integer) pairs[i + 1]);
        }
        return map;
    }

    private RecipeBook build(Set<String> stations, Recipe... recipes) {
        return RecipeBook.build(List.of(recipes), stations,
                id -> id.startsWith("farm:") || id.startsWith("minecraft:"),
                id -> id.startsWith("food:"),
                warnings::add);
    }

    @Test
    void matchesExactSetIgnoringOrder() {
        RecipeBook book = build(Set.of("pot"), recipe("soup", "pot", ing("farm:tomato", 2, "farm:salt", 1)));
        assertEquals("soup", book.match("pot", ing("farm:salt", 1, "farm:tomato", 2)).orElseThrow().id());
        assertTrue(warnings.isEmpty());
    }

    @Test
    void extraMissingOrWrongCountDoesNotMatch() {
        RecipeBook book = build(Set.of("pot"), recipe("soup", "pot", ing("farm:tomato", 2, "farm:salt", 1)));
        assertTrue(book.match("pot", ing("farm:tomato", 2)).isEmpty());
        assertTrue(book.match("pot", ing("farm:tomato", 3, "farm:salt", 1)).isEmpty());
        assertTrue(book.match("pot", ing("farm:tomato", 2, "farm:salt", 1, "farm:onion", 1)).isEmpty());
    }

    @Test
    void stationMustMatch() {
        RecipeBook book = build(Set.of("pot", "frying_pan"), recipe("soup", "pot", ing("farm:tomato", 1)));
        assertTrue(book.match("frying_pan", ing("farm:tomato", 1)).isEmpty());
    }

    @Test
    void sameIngredientSetOnSameStationIsRejected() {
        RecipeBook book = build(Set.of("pot"),
                recipe("first", "pot", ing("farm:tomato", 1)),
                recipe("second", "pot", ing("farm:tomato", 1)));
        assertEquals(1, book.all().size());
        assertEquals("first", book.match("pot", ing("farm:tomato", 1)).orElseThrow().id());
        assertEquals(1, warnings.size());
        assertTrue(warnings.get(0).contains("second"));
    }

    @Test
    void sameIngredientSetOnDifferentStationsIsAllowed() {
        RecipeBook book = build(Set.of("pot", "frying_pan"),
                recipe("a", "pot", ing("farm:tomato", 1)),
                recipe("b", "frying_pan", ing("farm:tomato", 1)));
        assertEquals(2, book.all().size());
        assertTrue(warnings.isEmpty());
    }

    @Test
    void sameIdsWithDifferentCountsAreDifferentSets() {
        RecipeBook book = build(Set.of("pot"),
                recipe("a", "pot", ing("farm:tomato", 1)),
                recipe("b", "pot", ing("farm:tomato", 2)));
        assertEquals(2, book.all().size());
    }

    @Test
    void duplicateRecipeIdIsRejected() {
        RecipeBook book = build(Set.of("pot"),
                recipe("a", "pot", ing("farm:tomato", 1)),
                recipe("a", "pot", ing("farm:tomato", 2)));
        assertEquals(1, book.all().size());
        assertEquals(1, warnings.size());
    }

    @Test
    void unknownStationRejectedOnlyWhenStationsAreKnown() {
        Recipe r = recipe("a", "grill", ing("farm:tomato", 1));
        assertTrue(build(Set.of("pot"), r).all().isEmpty());
        assertFalse(warnings.isEmpty());

        warnings.clear();
        // 조리 도구 목록이 비어 있으면(아직 station 모듈 미구현) 도구 ID 검증을 건너뛴다
        assertEquals(1, build(Set.of(), r).all().size());
        assertTrue(warnings.isEmpty());
    }

    @Test
    void badEntriesAreSkippedWithKoreanWarnings() {
        Recipe unknownIngredient = recipe("a", "pot", ing("mod:thing", 1));
        Recipe zeroCount = recipe("b", "pot", ing("farm:tomato", 0));
        Recipe noIngredients = recipe("c", "pot", ing());
        Recipe unknownResult = new Recipe("d", "d", "pot", ing("farm:tomato", 1), "farm:tomato", "other:x", 1, 10, 0, 0);
        Recipe badAmount = new Recipe("e", "e", "pot", ing("farm:tomato", 1), "farm:tomato", "food:e", 0, 10, 0, 0);
        Recipe badTime = new Recipe("f", "f", "pot", ing("farm:tomato", 1), "farm:tomato", "food:f", 1, 0, 0, 0);
        Recipe badMain = new Recipe("g", "g", "pot", ing("farm:tomato", 1), "farm:onion", "food:g", 1, 10, 0, 0);
        Recipe badId = recipe("Bad Id", "pot", ing("farm:tomato", 1));
        Recipe negativeExp = new Recipe("h", "h", "pot", ing("farm:tomato", 1), "farm:tomato", "food:h", 1, 10, -1, 0);
        Recipe good = recipe("good", "pot", ing("farm:tomato", 9));

        RecipeBook book = build(Set.of("pot"), unknownIngredient, zeroCount, noIngredients, unknownResult,
                badAmount, badTime, badMain, badId, negativeExp, good);

        assertEquals(List.of("good"), book.all().stream().map(Recipe::id).toList());
        assertEquals(9, warnings.size());
        assertTrue(warnings.stream().allMatch(w -> w.contains("건너뜁니다")));
    }

    @Test
    void defaultMainIsLargestCountThenFirstListed() {
        assertEquals("b", RecipeBook.defaultMainIngredient(ing("a", 1, "b", 3, "c", 2)));
        assertEquals("a", RecipeBook.defaultMainIngredient(ing("a", 2, "b", 2)));
        assertEquals("x", RecipeBook.defaultMainIngredient(ing("x", 1)));
    }

    @Test
    void lookupAndGroupingKeepListedOrder() {
        RecipeBook book = build(Set.of("pot", "frying_pan"),
                recipe("p1", "pot", ing("farm:tomato", 1)),
                recipe("f1", "frying_pan", ing("farm:tomato", 1)),
                recipe("p2", "pot", ing("farm:onion", 1)));
        assertEquals("p2", book.byId("p2").orElseThrow().id());
        assertTrue(book.byId("zzz").isEmpty());
        assertEquals(List.of("pot", "frying_pan"), List.copyOf(book.groupedByStation().keySet()));
        assertEquals(List.of("p1", "p2"), book.groupedByStation().get("pot").stream().map(Recipe::id).toList());
    }
}
