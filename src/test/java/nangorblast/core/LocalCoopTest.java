package nangorblast.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import nangorblast.boss.Boss;
import nangorblast.input.InputKey;
import nangorblast.input.PlayerCommands;
import nangorblast.model.DamageSource;
import nangorblast.model.GameState;

class LocalCoopTest {
    private final GreenGardenSessionFactory factory = new GreenGardenSessionFactory(null, PlayMode.COOP);

    @Test
    void twoPlayersHaveIndependentControlsStatsAndBombs() throws Exception {
        try (var engine = new GameEngine(factory)) {
            engine.start();
            var controls = PlayerCommands.bindings();
            assertEquals(2, engine.snapshot().players().size());
            engine.submit(controls.get(InputKey.S));
            engine.submit(controls.get(InputKey.RIGHT));
            engine.advance(0.2);
            var players = engine.snapshot().players();
            assertTrue(players.getFirst().remoteUnlocked());
            assertFalse(players.getLast().remoteUnlocked());
            engine.submit(controls.get(InputKey.EIGHT));
            engine.submit(controls.get(InputKey.ENTER));
            engine.advance(0.02);
            players = engine.snapshot().players();
            assertEquals(0, players.getFirst().activeBombs());
            assertEquals(1, players.getLast().activeBombs());
            assertTrue(engine.snapshot().sprites().stream().anyMatch(sprite -> sprite.symbol() == 'O'));
        }
    }

    @Test
    void oneBlastCanHitBothTeammates() throws Exception {
        try (var engine = new GameEngine(factory)) {
            engine.start();
            engine.submit(PlayerCommands.bindings().get(InputKey.ENTER));
            engine.advance(3);
            assertEquals(2, engine.snapshot().players().getFirst().lives());
            assertEquals(2, engine.snapshot().players().getLast().lives());
            assertEquals(GameState.PLAYING, engine.getState());
        }
    }

    @Test
    void coOpNeedsOnlyBossDefeatedAndOneLivingPlayerOnExit() throws Exception {
        GameSession session = factory.create();
        var world = session.world();
        try (var engine = new GameEngine(() -> session)) {
            engine.start();
            world.players().getFirst().takeDamage(3, DamageSource.EXPLOSION);
            world.players().getLast().setPosition(world.map().exit());
            engine.advance(0);
            assertEquals(GameState.PLAYING, engine.getState());
            assertFalse(engine.snapshot().exitUnlocked());

            world.enemies().stream().filter(Boss.class::isInstance).findFirst().orElseThrow().deactivate();
            engine.advance(0);
            assertEquals(5, engine.snapshot().enemiesLeft());
            assertEquals(GameState.WIN, engine.getState());
        }
    }

    @Test
    void losingBothPlayersEndsCoop() throws Exception {
        GameSession session = factory.create();
        try (var engine = new GameEngine(() -> session)) {
            engine.start();
            session.world().players().forEach(player -> player.takeDamage(3, DamageSource.EXPLOSION));
            engine.advance(0);
            assertEquals(GameState.LOSE, engine.getState());
            assertEquals(0, engine.snapshot().score());
        }
    }
}
