package nangorblast.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class GameTimerTest {
    @Test
    void countsFractionalSecondsAndNeverGoesBelowZero() {
        var timer = new GameTimer();
        assertEquals(300, timer.getRemaining());
        timer.tick(0.25);
        assertEquals(300, timer.getRemaining());
        timer.tick(0.75);
        assertEquals(299, timer.getRemaining());
        timer.tick(1000);
        assertEquals(0, timer.getRemaining());
        assertTrue(timer.isExpired());
        timer.reset();
        assertEquals(300, timer.getRemaining());
        assertFalse(timer.isExpired());
    }

    @Test
    void rejectsInvalidTimeWithoutChangingTheTimer() {
        var timer = new GameTimer();
        for (double invalid : new double[]{-1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> timer.tick(invalid));
        }
        assertEquals(300, timer.getRemaining());
    }
}
