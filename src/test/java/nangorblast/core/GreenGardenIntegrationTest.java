package nangorblast.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import nangorblast.block.DestructibleBlock;
import nangorblast.block.ReinforcedBlock;
import nangorblast.bomb.BombType;
import nangorblast.bomb.NormalBomb;
import nangorblast.bomb.RemoteBomb;
import nangorblast.input.InputKey;
import nangorblast.input.PlayerCommands;
import nangorblast.model.DamageSource;
import nangorblast.model.GameState;
import nangorblast.model.Position;
import nangorblast.powerup.PowerUpType;

class GreenGardenIntegrationTest {
    private final GreenGardenSessionFactory factory = new GreenGardenSessionFactory(null);

    @Test
    void productionSessionLoadsMapAndRestartResetsGameplay() throws Exception {
        try (var engine = new GameEngine(factory)) {
            engine.start();
            var initial = engine.snapshot();
            assertEquals(14, initial.width());
            assertEquals(10, initial.height());
            assertEquals(6, initial.enemiesLeft());
            assertEquals(8, initial.boss().health());
            assertEquals(300, initial.seconds());
            assertEquals(0, initial.score());
            assertFalse(initial.exitUnlocked());

            var controls = PlayerCommands.bindings();
            engine.submit(controls.get(InputKey.S));
            engine.advance(0.2);
            assertTrue(engine.snapshot().players().getFirst().remoteUnlocked());
            engine.submit(controls.get(InputKey.THREE));
            engine.submit(controls.get(InputKey.SPACE));
            engine.advance(3);
            assertTrue(engine.snapshot().sprites().stream().anyMatch(sprite -> sprite.symbol() == '@'));
            engine.submit(controls.get(InputKey.Q));
            engine.advance(0.02);
            assertEquals(2, engine.snapshot().players().getFirst().lives());
            assertTrue(engine.snapshot().sprites().stream().anyMatch(sprite -> sprite.symbol() == '*'));

            engine.restart();
            var fresh = engine.snapshot();
            assertEquals(initial.players(), fresh.players());
            assertEquals(initial.blocks(), fresh.blocks());
            assertEquals(300, fresh.seconds());
            assertEquals(0, fresh.score());
        }
    }

    @Test
    void chainResolvesInOneTickAndEachDetonationHappensOnce() throws Exception {
        var session = factory.create();
        var world = session.world();
        var player = world.players().getFirst();
        var first = new NormalBomb(new Position(4, 8), player);
        var remote = new RemoteBomb(new Position(5, 8), player);
        world.addBomb(first);
        world.addBomb(remote);
        var dropTile = new Position(6, 8);
        var crate = (DestructibleBlock) world.map().blockAt(dropTile).orElseThrow();
        crate.setHiddenPowerUp(PowerUpType.FIRE_UP);

        try (var engine = new GameEngine(() -> session)) {
            engine.start();
            engine.advance(3);
            assertTrue(first.isExploded());
            assertTrue(remote.isExploded());
            assertEquals(2, world.explosions().size());
            assertTrue(world.map().isWalkable(dropTile));
            assertTrue(world.explosions().stream().noneMatch(explosion -> explosion.tiles().contains(dropTile)));
            assertTrue(world.powerUps().stream().anyMatch(item ->
                    item.getType() == PowerUpType.FIRE_UP && item.getPosition().equals(dropTile)));
            engine.pause();
            engine.advance(1);
            assertEquals(2, world.explosions().size());
            engine.resume();
            engine.advance(0.5);
            assertTrue(world.explosions().isEmpty());
        }
    }

    @Test
    void onlyPumpedBombClearsReinforcedTileAndFlameStopsAtBlock() throws Exception {
        var session = factory.create();
        var world = session.world();
        var player = world.players().getFirst();
        player.setPosition(new Position(3, 4));
        Position reinforced = new Position(4, 4);
        player.placeBomb(world).detonate(world).update(0, world);
        assertInstanceOf(ReinforcedBlock.class, world.map().blockAt(reinforced).orElseThrow());

        player.setPosition(new Position(3, 4));
        player.selectBombType(BombType.PUMPED);
        var blast = player.placeBomb(world).detonate(world);
        blast.update(0, world);
        assertTrue(world.map().isWalkable(reinforced));
        assertFalse(blast.tiles().contains(reinforced));
        assertFalse(blast.tiles().contains(new Position(5, 4)));
        assertTrue(world.map().blockAt(new Position(3, 2)).isEmpty());
    }

    @Test
    void exitNeedsAllEnemiesAndDefeatedEnemyScoresOnce() throws Exception {
        var session = factory.create();
        var world = session.world();
        try (var engine = new GameEngine(() -> session)) {
            engine.start();
            world.players().getFirst().setPosition(world.map().exit());
            var normal = world.enemies().getFirst();
            assertTrue(normal.takeDamage(1, DamageSource.EXPLOSION));
            assertFalse(normal.takeDamage(1, DamageSource.EXPLOSION));
            engine.advance(0);
            assertEquals(GameState.PLAYING, engine.getState());
            assertEquals(100, engine.snapshot().score());

            // Lesapkan sisa musuh untuk mengisolasi kondisi game-over dan bonus engine.
            world.enemies().forEach(enemy -> enemy.deactivate());
            engine.advance(1);
            assertEquals(GameState.WIN, engine.getState());
            assertEquals(3390, engine.snapshot().score());
            engine.advance(1);
            assertEquals(3390, engine.snapshot().score());
        }
    }

    @Test
    void invalidMapLeavesEngineInMenuAndTimeoutDoesNotAwardBonus() throws Exception {
        try (var invalid = new GameEngine(new GreenGardenSessionFactory("config/tidak-ada.txt"));
             var engine = new GameEngine(factory)) {
            assertThrows(GameInitializationException.class, invalid::start);
            assertEquals(GameState.MENU, invalid.getState());
            engine.start();
            engine.advance(300);
            assertEquals(GameState.LOSE, engine.getState());
            assertEquals(0, engine.snapshot().score());
        }
    }
}
