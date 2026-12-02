package nangorblast.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;

import org.junit.jupiter.api.Test;

import nangorblast.bomb.BombType;
import nangorblast.boss.BossState;
import nangorblast.input.InputKey;
import nangorblast.input.PlayerCommands;
import nangorblast.model.Position;

class DracoPracticeTest {
    @Test
    void dodgeTheTelegraphThenTimeAPumpedBombInsideVulnerabilityWindow() throws Exception {
        try (var engine = new GameEngine(new GreenGardenSessionFactory(null, PlayMode.DRACO_PRACTICE))) {
            engine.start();
            var before = engine.snapshot();
            assertEquals(1, before.enemiesLeft());
            assertEquals(BombType.PUMPED, before.players().getFirst().selectedBomb());
            assertTrue(before.players().getFirst().remoteUnlocked());
            assertTrue(before.sprites().stream().anyMatch(sprite ->
                    sprite.symbol() == 'P' && sprite.position().equals(new Position(8, 7))));

            var commands = PlayerCommands.bindings();
            engine.submit(commands.get(InputKey.SPACE));
            engine.advance(1.5);
            assertEquals(BossState.WARNING, engine.snapshot().boss().stage());
            assertTrue(Set.of("Fire Breath", "Swoop").contains(engine.snapshot().boss().attack()));
            engine.submit(commands.get(InputKey.S));
            engine.advance(0.2);
            engine.submit(commands.get(InputKey.D));
            engine.advance(0.8);
            assertEquals(BossState.ATTACKING, engine.snapshot().boss().stage());
            engine.advance(1);
            assertEquals(40, engine.snapshot().boss().vulnerableTenths());
            engine.advance(1.02);
            assertTrue(engine.snapshot().boss().vulnerableTenths() < 40);
            assertEquals(6, engine.snapshot().boss().health());
            assertEquals(3, engine.snapshot().players().getFirst().lives());

            engine.restart();
            assertEquals(8, engine.snapshot().boss().health());
            assertEquals(300, engine.snapshot().seconds());
            assertEquals(0, engine.snapshot().score());
        }
    }
}
