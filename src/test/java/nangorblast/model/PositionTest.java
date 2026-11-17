package nangorblast.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PositionTest {

    @Test
    void moveRightIncreasesX() {
        assertEquals(new Position(3, 2), new Position(2, 2).move(Direction.RIGHT));
    }

    @Test
    void moveUpDecreasesY() {
        assertEquals(new Position(2, 1), new Position(2, 2).move(Direction.UP));
    }

    @Test
    void distanceIsManhattan() {
        assertEquals(5, new Position(1, 1).distanceTo(new Position(4, 3)));
    }
}
