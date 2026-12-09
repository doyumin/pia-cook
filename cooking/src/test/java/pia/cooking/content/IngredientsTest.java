package pia.cooking.content;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IngredientsTest {

    @Test
    void emptyByDefaultAndIgnoresInvalidAdds() {
        Ingredients tally = new Ingredients().add(null, 1, 3).add("a", 1, 0).add("a", 1, -2);
        assertTrue(tally.isEmpty());
    }

    @Test
    void countsSumAcrossGrades() {
        Ingredients tally = new Ingredients().add("a", 1, 2).add("a", 3, 1).add("b", 2, 4).add("a", 1, 1);
        assertEquals(Map.of("a", 4, "b", 4), tally.counts());
    }

    @Test
    void entriesKeepGradesSeparate() {
        Ingredients tally = new Ingredients().add("a", 1, 2).add("a", 3, 1).add("a", 1, 1);
        List<Ingredients.Entry> entries = tally.entries();
        assertEquals(2, entries.size());
        assertTrue(entries.contains(new Ingredients.Entry("a", 1, 3)));
        assertTrue(entries.contains(new Ingredients.Entry("a", 3, 1)));
    }

    @Test
    void gradeIsClamped() {
        assertEquals(List.of(new Ingredients.Entry("a", 5, 1)), new Ingredients().add("a", 12, 1).entries());
    }
}
