package nangorblast.score;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import nangorblast.enemy.Enemy;
import nangorblast.model.GameWorld;
import nangorblast.model.Position;

class ScoreManagerTest {

    /** Test double enemy dengan nilai skor tertentu. */
    private static class FakeEnemy extends Enemy {
        private final int value;

        FakeEnemy(int value) {
            super(new Position(0, 0));
            this.value = value;
        }

        @Override public int getScoreValue() { return value; }
        @Override public char symbol() { return 'E'; }

        /** Wajib setelah Enemy Daghif mengimplementasikan Updatable; tanpa @Override agar juga lolos sebelum itu. */
        public void update(double dtSeconds, GameWorld world) { }
    }

    @Test
    void startsAtZero() {
        assertEquals(0, new ScoreManager().getScore());
    }

    @Test
    void addAccumulates() {
        ScoreManager s = new ScoreManager();
        s.add(100);
        s.add(250);
        assertEquals(350, s.getScore());
    }

    @Test
    void addZeroIsAllowedAndNegativeRejected() {
        ScoreManager s = new ScoreManager();
        s.add(0);
        assertEquals(0, s.getScore());
        assertThrows(IllegalArgumentException.class, () -> s.add(-1));
        assertEquals(0, s.getScore());
    }

    @Test
    void resetReturnsToZero() {
        ScoreManager s = new ScoreManager();
        s.add(500);
        s.reset();
        assertEquals(0, s.getScore());
    }

    @Test
    void defeatedEnemyAddsItsScoreValue() {
        ScoreManager s = new ScoreManager();
        s.onEnemyDefeated(new FakeEnemy(100));
        s.onEnemyDefeated(new FakeEnemy(1000));
        assertEquals(1100, s.getScore());
    }

    @Test
    void winBonusUsesLivesAndSecondsLeft() {
        ScoreManager s = new ScoreManager();
        s.applyWinBonus(3, 120);
        assertEquals(3 * ScoreManager.LIFE_BONUS + 120 * ScoreManager.TIME_BONUS, s.getScore());
        assertEquals(1500, s.getScore());
    }

    @Test
    void winBonusIsAddedOnTopOfExistingScore() {
        ScoreManager s = new ScoreManager();
        s.add(400);
        s.applyWinBonus(1, 0);
        assertEquals(500, s.getScore());
    }

    @Test
    void winBonusRejectsNegativeInput() {
        ScoreManager s = new ScoreManager();
        assertThrows(IllegalArgumentException.class, () -> s.applyWinBonus(-1, 10));
        assertThrows(IllegalArgumentException.class, () -> s.applyWinBonus(1, -10));
        assertEquals(0, s.getScore());
    }
}
