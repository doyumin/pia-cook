package pia.cooking.content;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GradeTest {

    @Test
    void namesAndStars() {
        assertEquals("일반", Grade.name(1));
        assertEquals("고급", Grade.name(2));
        assertEquals("희귀", Grade.name(3));
        assertEquals("영웅", Grade.name(4));
        assertEquals("전설", Grade.name(5));
        assertEquals("★☆☆☆☆", Grade.stars(1));
        assertEquals("★★★★★", Grade.stars(5));
    }

    @Test
    void outOfRangeIsClamped() {
        assertEquals("일반", Grade.name(0));
        assertEquals("전설", Grade.name(9));
        assertEquals("★★★★★", Grade.stars(99));
    }

    @Test
    void durationGrowsTwentyFivePercentPerGrade() {
        assertEquals(160, Grade.scaledDurationTicks(8, 1, 0.25));
        assertEquals(200, Grade.scaledDurationTicks(8, 2, 0.25));
        assertEquals(240, Grade.scaledDurationTicks(8, 3, 0.25));
        assertEquals(280, Grade.scaledDurationTicks(8, 4, 0.25));
        assertEquals(320, Grade.scaledDurationTicks(8, 5, 0.25));
    }

    @Test
    void durationIsAtLeastOneTickAndIgnoresNegativeRate() {
        assertEquals(1, Grade.scaledDurationTicks(0, 5, 0.25));
        assertEquals(160, Grade.scaledDurationTicks(8, 5, -1));
    }

    @Test
    void cookTimeScalesWithMasteryAndHasOneSecondMinimum() {
        assertEquals(20, CookTimes.scale(20, 1.0));
        assertEquals(16, CookTimes.scale(20, 0.8));
        assertEquals(1, CookTimes.scale(1, 0.1));
        assertEquals(1, CookTimes.scale(2, 0.01));
        assertEquals(20, CookTimes.scale(20, Double.NaN));
        assertEquals(20, CookTimes.scale(20, 0));
    }
}
