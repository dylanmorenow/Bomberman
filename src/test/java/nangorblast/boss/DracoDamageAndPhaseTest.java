package nangorblast.boss;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import nangorblast.boss.BossTestFixtures.DamageablePlayer;
import nangorblast.boss.BossTestFixtures.FixedRandom;
import nangorblast.boss.BossTestFixtures.StubGameWorld;
import nangorblast.boss.BossTestFixtures.StubMapGrid;
import nangorblast.model.DamageSource;
import nangorblast.model.Position;

class DracoDamageAndPhaseTest {

    @Test
    void initialStats() {
        Draco draco = new Draco(new Position(10, 7));

        assertEquals(8, draco.getHealth());
        assertEquals(8, draco.getMaxHealth());
        assertEquals(1, draco.getCurrentPhase());
        assertEquals(500, draco.getScoreValue());
        assertEquals('B', draco.symbol());
        assertTrue(draco.isAlive());
        assertFalse(draco.isVulnerable());
        assertEquals(4, draco.getAvailablePatterns().size());
    }

    @Test
    void ignoresDamageWhenNotVulnerable() {
        Draco draco = new Draco(new Position(5, 5));

        assertFalse(draco.takeDamage(1, DamageSource.EXPLOSION));
        assertFalse(draco.takeDamage(2, DamageSource.EXPLOSION));
        assertEquals(8, draco.getHealth());
        assertEquals(1, draco.getCurrentPhase());
    }

    @Test
    void entersPhaseTwoWhenHealthReachesOrPassesHalf() {
        StubMapGrid map = BossTestFixtures.openMap(14, 10);
        DamageablePlayer player = new DamageablePlayer(new Position(8, 5));
        StubGameWorld world = new StubGameWorld(map, player);
        Draco draco = new Draco(new Position(5, 5), 0.0, new FixedRandom(0));
        world.addEnemy(draco);

        draco.update(0.0, world);
        draco.update(Boss.WARNING_DURATION, world);
        draco.update(FireBreathAttack.PHASE_1_DURATION, world);
        assertTrue(draco.isVulnerable());

        assertTrue(draco.takeDamage(1, DamageSource.EXPLOSION));
        assertTrue(draco.takeDamage(2, DamageSource.EXPLOSION));
        assertEquals(5, draco.getHealth());
        assertEquals(1, draco.getCurrentPhase());

        // Pumped Bomb (-2 HP): 5 -> 3 tetap masuk Fase 2
        assertTrue(draco.takeDamage(2, DamageSource.EXPLOSION));
        assertEquals(3, draco.getHealth());
        assertEquals(2, draco.getCurrentPhase());
    }

    @Test
    void notifiesObserverOnceOnDefeat() {
        StubMapGrid map = BossTestFixtures.openMap(14, 10);
        DamageablePlayer player = new DamageablePlayer(new Position(8, 5));
        StubGameWorld world = new StubGameWorld(map, player);
        Draco draco = new Draco(new Position(5, 5), 0.0, new FixedRandom(0));
        world.addEnemy(draco);

        AtomicInteger calls = new AtomicInteger();
        AtomicInteger score = new AtomicInteger();
        draco.addObserver(enemy -> {
            calls.incrementAndGet();
            score.addAndGet(enemy.getScoreValue());
        });

        draco.update(0.0, world);
        draco.update(Boss.WARNING_DURATION, world);
        draco.update(FireBreathAttack.PHASE_1_DURATION, world);

        for (int i = 0; i < 4; i++) {
            assertTrue(draco.takeDamage(2, DamageSource.EXPLOSION));
        }

        assertEquals(0, draco.getHealth());
        assertFalse(draco.isAlive());
        assertFalse(draco.isActive());
        assertEquals(BossState.DEFEATED, draco.getBossState());
        assertEquals(1, calls.get());
        assertEquals(500, score.get());

        assertFalse(draco.takeDamage(2, DamageSource.EXPLOSION));
        assertEquals(1, calls.get());
    }
}
