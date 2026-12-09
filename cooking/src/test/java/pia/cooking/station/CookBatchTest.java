package pia.cooking.station;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CookBatchTest {
    @Test
    void completionUsesWallClockAndSurvivesReconstruction() {
        UUID cookerId = UUID.randomUUID();
        var started = CookBatch.start("완성된 요리", "soup", 4, cookerId, 10_000, 5);
        var restored = new CookBatch<>(started.result(), started.recipe(), started.grade(),
                started.cookerId(), started.startedAt(), started.seconds());

        assertFalse(restored.ready(14_999));
        assertEquals(1, restored.remainingSeconds(14_999));
        assertEquals(2, restored.remainingSeconds(13_999));
        assertTrue(restored.ready(15_000));
        assertTrue(restored.ready(90_000));
        assertEquals(0, restored.remainingSeconds(90_000));
        assertEquals(started, restored);
    }

    @Test
    void zeroOrNegativeDurationFinishesImmediately() {
        assertTrue(CookBatch.start("요리", "soup", 1, null, 10_000, 0).ready(10_000));
        assertTrue(CookBatch.start("요리", "soup", 1, null, 10_000, -1).ready(10_000));
    }

    @Test
    void longDurationDoesNotOverflowMilliseconds() {
        var batch = CookBatch.start("요리", "soup", 1, null, 10_000, Integer.MAX_VALUE);
        assertEquals(Integer.MAX_VALUE, batch.remainingSeconds(10_000));
        assertFalse(batch.ready(11_000));
        assertNull(batch.cookerId());
    }
}
