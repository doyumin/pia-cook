package pia.cooking.station;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class StationLayoutTest {
    @ParameterizedTest
    @CsvSource({"1, 9", "5, 9", "7, 9", "8, 18", "16, 18", "17, 27", "52, 54"})
    void outputAndButtonHaveDedicatedSlots(int ingredients, int size) {
        var layout = new StationLayout(ingredients);

        assertEquals(size, layout.size());
        assertEquals(ingredients, layout.output());
        assertEquals(ingredients + 1, layout.button());
        assertTrue(layout.isIngredient(0));
        assertTrue(layout.isIngredient(ingredients - 1));
        assertFalse(layout.isIngredient(layout.output()));
        assertFalse(layout.isIngredient(layout.button()));
        assertFalse(layout.isIngredient(size));
        assertFalse(layout.isIngredient(-1));
    }

    @Test
    void rejectsLayoutsWithoutRoomForAllSlots() {
        assertThrows(IllegalArgumentException.class, () -> new StationLayout(0));
        assertThrows(IllegalArgumentException.class, () -> new StationLayout(53));
    }
}
