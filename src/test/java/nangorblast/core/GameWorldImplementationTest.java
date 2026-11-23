package nangorblast.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import nangorblast.bomb.Bomb;
import nangorblast.bomb.BombType;
import nangorblast.explosion.Explosion;
import nangorblast.model.Position;
import nangorblast.powerup.PowerUp;
import nangorblast.powerup.PowerUpType;

class GameWorldImplementationTest {
    @Test
    void collisionChecksBoundsBlocksAndActiveEntities() {
        var world = TestWorlds.create();
        var player = world.players().getFirst();
        assertFalse(world.isFree(new Position(-1, 1), player));
        assertFalse(world.isFree(new Position(14, 1), player));
        assertFalse(world.isFree(new Position(0, 0), player));
        assertTrue(world.isFree(player.getPosition(), player));
        assertFalse(world.isFree(player.getPosition(), null));

        Bomb bomb = new Bomb(new Position(2, 1), player) {
            public BombType type() { return BombType.NORMAL; }
            public char symbol() { return 'o'; }
        };
        world.addBomb(bomb);
        world.addBomb(bomb);
        assertEquals(1, world.bombs().size());
        assertFalse(world.isFree(bomb.getPosition(), player));
        bomb.deactivate();
        assertTrue(world.isFree(bomb.getPosition(), player));
    }

    @Test
    void snapshotsDoNotChangeWhenTheRegistryChanges() {
        var world = TestWorlds.create();
        var first = new Explosion(new Position(2, 2));
        world.addExplosion(first);
        var snapshot = world.explosions();
        assertThrows(UnsupportedOperationException.class, snapshot::clear);
        world.addExplosion(new Explosion(new Position(3, 2)));
        assertEquals(List.of(first), snapshot);
        first.deactivate();
        world.removeInactive();
        assertEquals(1, world.explosions().size());

        var powerUp = new PowerUp(new Position(4, 2), PowerUpType.HEART);
        world.addPowerUp(powerUp);
        assertTrue(world.isFree(powerUp.getPosition(), null));
        powerUp.deactivate();
        world.removeInactive();
        assertTrue(world.powerUps().isEmpty());
    }

    @Test
    void scoreIsDelegatedAndTheLockIsReleasedAfterFailure() {
        var score = new AtomicInteger();
        var world = TestWorlds.create(List.of(), score::addAndGet);
        world.addScore(100);
        assertEquals(100, score.get());
        assertThrows(IllegalArgumentException.class, () -> world.addScore(-1));
        assertThrows(IllegalStateException.class, () -> world.withLock(() -> {
            throw new IllegalStateException("gagal");
        }));
        world.addScore(500);
        assertEquals(600, score.get());
    }

    @Test
    void concurrentChangesUseTheSameWorldLock() throws Exception {
        var world = TestWorlds.create();
        try (var executor = Executors.newFixedThreadPool(4)) {
            var tasks = new java.util.ArrayList<java.util.concurrent.Future<?>>();
            for (int i = 0; i < 100; i++) {
                tasks.add(executor.submit(() -> {
                    world.addExplosion(new Explosion(new Position(2, 2)));
                    world.withLock(() -> world.explosions().forEach(Explosion::deactivate));
                    world.removeInactive();
                }));
            }
            for (var task : tasks) {
                task.get(5, TimeUnit.SECONDS);
            }
        }
        assertTrue(world.explosions().isEmpty());
    }
}
