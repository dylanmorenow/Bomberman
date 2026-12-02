package nangorblast.boss;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import nangorblast.boss.BossTestFixtures.DamageablePlayer;
import nangorblast.boss.BossTestFixtures.FixedRandom;
import nangorblast.boss.BossTestFixtures.StubGameWorld;
import nangorblast.boss.BossTestFixtures.StubMapGrid;
import nangorblast.model.DamageSource;
import nangorblast.model.Position;

class DracoStateMachineTest {

    @Test
    void targetLockedDuringWarning() {
        StubMapGrid map = BossTestFixtures.openMap(14, 10);
        DamageablePlayer player = new DamageablePlayer(new Position(8, 5));
        StubGameWorld world = new StubGameWorld(map, player);
        Draco draco = new Draco(new Position(5, 5), 0.5, new FixedRandom(0));
        world.addEnemy(draco);

        draco.update(0.5, world);
        assertEquals(BossState.WARNING, draco.getBossState());
        assertInstanceOf(FireBreathAttack.class, draco.getCurrentPattern());
        Set<Position> locked = draco.getWarningTiles();
        assertFalse(locked.isEmpty());
        assertTrue(draco.getActiveTiles().isEmpty());

        player.setPosition(new Position(5, 2));
        draco.update(0.5, world);
        assertEquals(locked, draco.getWarningTiles());

        draco.update(0.5, world);
        assertEquals(BossState.ATTACKING, draco.getBossState());
        assertTrue(draco.getWarningTiles().isEmpty());
        assertEquals(locked, draco.getActiveTiles());
        assertEquals(0, player.getTotalDamage());
    }

    @Test
    void vulnerableWindowOnlyFirstFourSeconds() {
        StubMapGrid map = BossTestFixtures.openMap(14, 10);
        DamageablePlayer player = new DamageablePlayer(new Position(8, 5));
        StubGameWorld world = new StubGameWorld(map, player);
        Draco draco = new Draco(new Position(5, 5), 0.0, new FixedRandom(0));
        world.addEnemy(draco);

        draco.update(0.0, world);
        assertFalse(draco.isVulnerable());
        draco.update(Boss.WARNING_DURATION, world);
        assertFalse(draco.isVulnerable());
        draco.update(FireBreathAttack.PHASE_1_DURATION, world);

        assertEquals(BossState.COOLDOWN, draco.getBossState());
        assertTrue(draco.isVulnerable());

        draco.update(3.9, world);
        assertTrue(draco.isVulnerable());

        draco.update(0.15, world);
        assertEquals(BossState.COOLDOWN, draco.getBossState());
        assertFalse(draco.isVulnerable());

        draco.update(0.95, world);
        assertEquals(BossState.WARNING, draco.getBossState());
    }

    @Test
    void wingGustDoesNotMakeDracoVulnerable() {
        StubMapGrid map = BossTestFixtures.openMap(14, 10);
        DamageablePlayer player = new DamageablePlayer(new Position(6, 6));
        StubGameWorld world = new StubGameWorld(map, player);
        Draco draco = new Draco(new Position(5, 5), 0.0, new FixedRandom(0));
        world.addEnemy(draco);

        draco.update(0.0, world);
        assertInstanceOf(WingGustAttack.class, draco.getCurrentPattern());
        draco.update(Boss.WARNING_DURATION, world);
        draco.update(WingGustAttack.DURATION, world);

        assertEquals(BossState.COOLDOWN, draco.getBossState());
        assertFalse(draco.isVulnerable());
    }

    @Test
    void doesNotRepeatSamePattern() {
        StubMapGrid map = BossTestFixtures.openMap(14, 10);
        DamageablePlayer player = new DamageablePlayer(new Position(9, 5));
        StubGameWorld world = new StubGameWorld(map, player);
        Draco draco = new Draco(new Position(5, 5), 0.0, new FixedRandom(0));
        world.addEnemy(draco);

        draco.update(0.0, world);
        AttackPattern first = draco.getCurrentPattern();
        draco.update(Boss.WARNING_DURATION, world);
        draco.update(first.durationSeconds(1), world);
        draco.update(Boss.COOLDOWN_DURATION, world);

        assertEquals(BossState.WARNING, draco.getBossState());
        assertNotEquals(first, draco.getCurrentPattern());
    }

    @Test
    void repeatsOnlyAvailablePatternIfNoOtherChoice() {
        StubMapGrid map = BossTestFixtures.openMap(14, 10);
        DamageablePlayer player = new DamageablePlayer(new Position(6, 6));
        StubGameWorld world = new StubGameWorld(map, player);
        Draco draco = new Draco(new Position(5, 5), 0.0, new FixedRandom(0));
        world.addEnemy(draco);

        draco.update(0.0, world);
        AttackPattern first = draco.getCurrentPattern();
        assertInstanceOf(WingGustAttack.class, first);
        draco.update(Boss.WARNING_DURATION, world);
        draco.update(WingGustAttack.DURATION, world);
        draco.update(Boss.COOLDOWN_DURATION, world);

        assertEquals(first, draco.getCurrentPattern());
    }

    @Test
    void attackHitsEachPlayerOnceAndSupportsCoop() {
        StubMapGrid map = BossTestFixtures.openMap(14, 10);
        DamageablePlayer p1 = new DamageablePlayer(new Position(7, 5));
        DamageablePlayer p2 = new DamageablePlayer(new Position(9, 5));
        StubGameWorld world = new StubGameWorld(map, p1, p2);
        Draco draco = new Draco(new Position(5, 5), 0.0, new FixedRandom(0));
        world.addEnemy(draco);

        draco.update(0.0, world);
        draco.update(Boss.WARNING_DURATION, world);
        for (int i = 0; i < 10; i++) {
            draco.update(0.05, world);
        }

        assertEquals(1, p1.getTotalDamage());
        assertEquals(List.of(DamageSource.BOSS_ATTACK), p1.getSources());
        assertEquals(1, p2.getTotalDamage());
        assertEquals(List.of(DamageSource.BOSS_ATTACK), p2.getSources());
    }

    @Test
    void contactDealsDamage() {
        StubMapGrid map = BossTestFixtures.openMap(14, 10);
        DamageablePlayer player = new DamageablePlayer(new Position(5, 5));
        StubGameWorld world = new StubGameWorld(map, player);
        Draco draco = new Draco(new Position(5, 5), 1.5, new FixedRandom(0));

        draco.update(0.02, world);

        assertEquals(1, player.getTotalDamage());
        assertEquals(List.of(DamageSource.ENEMY_CONTACT), player.getSources());
    }

    @Test
    void rejectsInvalidDeltaTime() {
        StubGameWorld world = new StubGameWorld(BossTestFixtures.openMap(14, 10));
        Draco draco = new Draco(new Position(5, 5));

        assertThrows(IllegalArgumentException.class, () -> draco.update(-0.1, world));
        assertThrows(IllegalArgumentException.class, () -> draco.update(Double.NaN, world));
    }
}
