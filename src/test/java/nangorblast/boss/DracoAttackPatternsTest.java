package nangorblast.boss;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;

import org.junit.jupiter.api.Test;

import nangorblast.boss.BossTestFixtures.DamageablePlayer;
import nangorblast.boss.BossTestFixtures.FixedRandom;
import nangorblast.boss.BossTestFixtures.StubBomb;
import nangorblast.boss.BossTestFixtures.StubEnemy;
import nangorblast.boss.BossTestFixtures.StubGameWorld;
import nangorblast.boss.BossTestFixtures.StubMapGrid;
import nangorblast.model.DamageSource;
import nangorblast.model.Direction;
import nangorblast.model.Position;

class DracoAttackPatternsTest {

    @Test
    void fireBreathStopsAtBlockAndFasterInPhaseTwo() {
        StubMapGrid map = BossTestFixtures.openMap(14, 10).addBlock(9, 5);
        DamageablePlayer player = new DamageablePlayer(new Position(7, 5));
        StubGameWorld world = new StubGameWorld(map, player);
        Draco draco = new Draco(new Position(5, 5));

        FireBreathAttack fire = new FireBreathAttack();
        assertTrue(fire.canUse(draco, world));
        assertTrue(fire.makesVulnerable());
        assertEquals(1.0, fire.durationSeconds(1));
        assertEquals(0.5, fire.durationSeconds(2));
        assertEquals(Direction.RIGHT, fire.resolveDirection(draco, world).orElseThrow());
        assertEquals(
                Set.of(new Position(6, 5), new Position(7, 5), new Position(8, 5)),
                fire.targetTiles(draco, world));

        map.addBlock(6, 5);
        assertFalse(fire.canUse(draco, world));
    }

    @Test
    void biteRangeIncreasesInPhaseTwo() {
        StubMapGrid map = BossTestFixtures.openMap(14, 10);
        DamageablePlayer player = new DamageablePlayer(new Position(5, 3));
        StubGameWorld world = new StubGameWorld(map, player);
        Draco draco = new Draco(new Position(5, 5), 0.0, new FixedRandom(0));
        world.addEnemy(draco);

        BiteAttack bite = new BiteAttack();
        assertFalse(bite.makesVulnerable());
        assertEquals(0.75, bite.durationSeconds(1));
        assertEquals(0.75, bite.durationSeconds(2));
        assertFalse(bite.canUse(draco, world));

        player.setPosition(new Position(5, 4));
        assertTrue(bite.canUse(draco, world));
        assertEquals(Set.of(new Position(5, 4)), bite.targetTiles(draco, world));

        enterPhaseTwo(draco, world, player);

        player.setPosition(new Position(5, 3));
        assertTrue(bite.canUse(draco, world));
        assertEquals(Set.of(new Position(5, 4), new Position(5, 3)), bite.targetTiles(draco, world));
    }

    @Test
    void swoopMovesAndStopsAtObstacle() {
        StubMapGrid map = BossTestFixtures.openMap(14, 10);
        DamageablePlayer player = new DamageablePlayer(new Position(9, 5));
        StubGameWorld world = new StubGameWorld(map, player);
        Draco draco = new Draco(new Position(5, 5), 0.0, new FixedRandom(1));
        world.addEnemy(draco);

        SwoopAttack swoop = new SwoopAttack();
        assertTrue(swoop.canUse(draco, world));
        assertTrue(swoop.makesVulnerable());
        assertEquals(1.0, swoop.durationSeconds(1));
        assertEquals(0.5, swoop.durationSeconds(2));
        assertEquals(
                Set.of(new Position(6, 5), new Position(7, 5), new Position(8, 5), new Position(9, 5)),
                swoop.targetTiles(draco, world));

        draco.update(0.0, world);
        assertInstanceOf(SwoopAttack.class, draco.getCurrentPattern());
        draco.update(Boss.WARNING_DURATION, world);
        for (int i = 0; i < 20; i++) {
            draco.update(0.05, world);
        }
        assertEquals(new Position(9, 5), draco.getPosition());
        assertEquals(BossState.COOLDOWN, draco.getBossState());
        assertTrue(draco.isVulnerable());

        // Terhalang bomb yang baru ditaruh di jalur
        StubGameWorld world2 = new StubGameWorld(BossTestFixtures.openMap(14, 10),
                new DamageablePlayer(new Position(9, 5)));
        Draco draco2 = new Draco(new Position(5, 5), 0.0, new FixedRandom(1));
        world2.addEnemy(draco2);
        draco2.update(0.0, world2);
        world2.addBomb(new StubBomb(new Position(8, 5)));
        draco2.update(Boss.WARNING_DURATION, world2);
        for (int i = 0; i < 20; i++) {
            draco2.update(0.05, world2);
        }
        assertEquals(new Position(7, 5), draco2.getPosition());

        // Terhalang enemy lain
        StubGameWorld world3 = new StubGameWorld(BossTestFixtures.openMap(14, 10),
                new DamageablePlayer(new Position(9, 5)));
        Draco draco3 = new Draco(new Position(5, 5), 0.0, new FixedRandom(1));
        world3.addEnemy(draco3);
        draco3.update(0.0, world3);
        world3.addEnemy(new StubEnemy(new Position(7, 5)));
        draco3.update(Boss.WARNING_DURATION, world3);
        for (int i = 0; i < 20; i++) {
            draco3.update(0.05, world3);
        }
        assertEquals(new Position(6, 5), draco3.getPosition());
    }

    @Test
    void wingGustAreaExpandsInPhaseTwoAndSkipsBlocks() {
        StubMapGrid map = BossTestFixtures.openMap(14, 10);
        DamageablePlayer player = new DamageablePlayer(new Position(8, 5));
        StubGameWorld world = new StubGameWorld(map, player);
        Draco draco = new Draco(new Position(5, 5), 0.0, new FixedRandom(0));
        world.addEnemy(draco);

        WingGustAttack gust = new WingGustAttack();
        assertFalse(gust.canUse(draco, world));
        player.setPosition(new Position(6, 6));
        assertTrue(gust.canUse(draco, world));
        assertFalse(gust.makesVulnerable());
        assertEquals(1.0, gust.durationSeconds(1));
        assertEquals(1.0, gust.durationSeconds(2));

        Set<Position> f1 = gust.targetTiles(draco, world);
        assertEquals(8, f1.size());
        assertFalse(f1.contains(new Position(5, 5)));

        enterPhaseTwo(draco, world, player);
        player.setPosition(new Position(7, 7));
        assertTrue(gust.canUse(draco, world));
        Set<Position> f2 = gust.targetTiles(draco, world);
        assertEquals(24, f2.size());

        map.addBlock(6, 6);
        assertEquals(23, gust.targetTiles(draco, world).size());
    }

    @Test
    void bossAreaRestrictsAttackTiles() {
        StubMapGrid map = BossTestFixtures.openMap(14, 10);
        DamageablePlayer player = new DamageablePlayer(new Position(7, 5));
        StubGameWorld world = new StubGameWorld(map, player);
        Draco draco = new Draco(new Position(5, 5));
        draco.setBossArea(Set.of(new Position(5, 5), new Position(6, 5), new Position(7, 5)));

        FireBreathAttack fire = new FireBreathAttack();
        assertEquals(Set.of(new Position(6, 5), new Position(7, 5)), fire.targetTiles(draco, world));
    }

    private static void enterPhaseTwo(Draco draco, StubGameWorld world, DamageablePlayer player) {
        player.setPosition(new Position(8, 5));
        draco.update(0.0, world);
        draco.update(Boss.WARNING_DURATION, world);
        draco.update(FireBreathAttack.PHASE_1_DURATION, world);
        assertTrue(draco.takeDamage(4, DamageSource.EXPLOSION));
        assertEquals(2, draco.getCurrentPhase());
        draco.setPosition(new Position(5, 5));
    }
}
