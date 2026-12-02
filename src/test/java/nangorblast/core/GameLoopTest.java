package nangorblast.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

import nangorblast.enemy.Enemy;
import nangorblast.model.GameState;
import nangorblast.model.GameWorld;
import nangorblast.model.Position;
import nangorblast.model.Updatable;

class GameLoopTest {
    private static final class UpdatingEnemy extends Enemy implements Updatable {
        int updates;
        double elapsed;

        UpdatingEnemy() { super(new Position(5, 5)); }
        public char symbol() { return 'E'; }
        public void update(double dt, GameWorld world) {
            updates++;
            elapsed += dt;
        }
    }

    private static final class Session implements GameSession {
        final GameWorldImplementation world;
        int lives = 3;
        boolean atExit;
        int bonuses;
        int bonusSeconds;

        Session(List<Enemy> enemies) {
            world = TestWorlds.create(enemies, points -> {});
        }

        public GameWorldImplementation world() { return world; }
        public int remainingLives() { return lives; }
        public boolean hasReachedExit() { return atExit; }
        public void awardWinBonus(int seconds) { bonuses++; bonusSeconds = seconds; }
    }

    @Test
    void pauseFreezesUpdatesCommandsAndTime() throws Exception {
        var enemy = new UpdatingEnemy();
        var session = new Session(List.of(enemy));
        var commands = new AtomicInteger();
        try (var engine = new GameEngine(() -> session)) {
            engine.start();
            assertTrue(engine.submit(world -> commands.incrementAndGet()));
            engine.advance(1);
            assertEquals(1, commands.get());
            assertEquals(1, enemy.updates);
            engine.submit(world -> commands.incrementAndGet());
            engine.pause();
            assertFalse(engine.submit(world -> commands.incrementAndGet()));
            engine.advance(100);
            assertEquals(299, engine.getRemainingSeconds());
            assertEquals(1, enemy.updates);
            engine.resume();
            engine.advance(1);
            assertEquals(1, commands.get());
            assertEquals(2, enemy.updates);
            assertEquals(2, enemy.elapsed);
        }
    }

    @Test
    void victoryRequiresAllEnemiesAndExitAndAwardsBonusOnce() throws Exception {
        var enemy = new UpdatingEnemy();
        var session = new Session(List.of(enemy));
        session.atExit = true;
        try (var engine = new GameEngine(() -> session)) {
            engine.start();
            engine.advance(1);
            assertEquals(GameState.PLAYING, engine.getState());
            enemy.deactivate();
            engine.advance(1);
            assertEquals(GameState.WIN, engine.getState());
            assertEquals(298, session.bonusSeconds);
            engine.advance(100);
            engine.resume();
            assertEquals(GameState.WIN, engine.getState());
            assertEquals(1, session.bonuses);
        }
        var noExit = new Session(List.of());
        try (var engine = new GameEngine(() -> noExit)) {
            engine.start();
            engine.advance(1);
            assertEquals(GameState.PLAYING, engine.getState());
        }
    }

    @Test
    void lifeOrTimerLossTakesPrecedenceOverVictory() throws Exception {
        var dead = new Session(List.of());
        dead.atExit = true;
        dead.lives = 0;
        var expired = new Session(List.of());
        expired.atExit = true;
        for (var session : List.of(dead, expired)) {
            try (var engine = new GameEngine(() -> session)) {
                engine.start();
                engine.advance(session == expired ? 300 : 1);
                assertEquals(GameState.LOSE, engine.getState());
                assertEquals(0, session.bonuses);
            }
        }
    }

    @Test
    void restartDiscardsPendingCommandsAndResetsTimer() throws Exception {
        var executed = new AtomicInteger();
        try (var engine = new GameEngine(() -> new Session(List.of()))) {
            engine.start();
            engine.advance(10);
            engine.submit(world -> executed.incrementAndGet());
            engine.restart();
            engine.advance(0);
            assertEquals(0, executed.get());
            assertEquals(300, engine.getRemainingSeconds());
        }
    }

    @Test
    void boundedQueueCannotStarveTheSimulation() throws Exception {
        var executed = new AtomicInteger();
        try (var engine = new GameEngine(() -> new Session(List.of()))) {
            engine.start();
            for (int i = 0; i < 256; i++) {
                assertTrue(engine.submit(world -> executed.incrementAndGet()));
            }
            assertFalse(engine.submit(world -> fail("Queue seharusnya penuh")));
            engine.advance(1);
            assertEquals(64, executed.get());
            assertEquals(299, engine.getRemainingSeconds());
        }
    }

    @Test
    void stateChangeFromCommandStopsTheCurrentCycle() throws Exception {
        var enemy = new UpdatingEnemy();
        try (var engine = new GameEngine(() -> new Session(List.of(enemy)))) {
            engine.start();
            engine.submit(world -> engine.backToMenu());
            engine.advance(5);
            assertEquals(GameState.MENU, engine.getState());
            assertEquals(0, enemy.updates);
            assertEquals(300, engine.getRemainingSeconds());
        }
    }

    @Test
    void scheduledWorkerRunsAndResumeResetsItsClock() throws Exception {
        var clock = new AtomicLong();
        try (var engine = new GameEngine(() -> new Session(List.of()), clock::get)) {
            assertThrows(IllegalStateException.class, engine::startLoop);
            engine.start();
            var first = new CountDownLatch(1);
            engine.submit(world -> first.countDown());
            engine.startLoop();
            engine.startLoop();
            assertTrue(first.await(5, TimeUnit.SECONDS));
            engine.pause();
            clock.set(TimeUnit.SECONDS.toNanos(100));
            engine.resume();
            var resumed = new CountDownLatch(1);
            engine.submit(world -> resumed.countDown());
            assertTrue(resumed.await(5, TimeUnit.SECONDS));
            assertEquals(300, engine.getRemainingSeconds());
            engine.backToMenu();
            assertFalse(engine.submit(world -> fail("Menu menolak aksi gameplay")));
        }
    }

    @Test
    void scheduledFailureReturnsToMenuWithAnObservableMessage() throws Exception {
        var attempted = new CountDownLatch(1);
        try (var engine = new GameEngine(() -> new Session(List.of()))) {
            engine.start();
            engine.submit(world -> {
                attempted.countDown();
                throw new IllegalStateException("Aksi gagal");
            });
            engine.startLoop();
            assertTrue(attempted.await(5, TimeUnit.SECONDS));
            assertEquals(GameState.MENU, engine.getState());
            assertTrue(engine.getFailureMessage().isPresent());
            engine.start();
            assertTrue(engine.getFailureMessage().isEmpty());
        }
    }

    @Test
    void eachCycleUpdatesActorsInOrderIncludingANewExplosion() throws Exception {
        var events = new java.util.ArrayList<String>();
        class TestPlayer extends nangorblast.player.Player implements Updatable {
            TestPlayer() { super(new Position(1, 1)); }
            public void update(double dt, GameWorld world) { events.add("player"); }
        }
        class TestEnemy extends Enemy implements Updatable {
            TestEnemy() { super(new Position(5, 5)); }
            public char symbol() { return 'E'; }
            public void update(double dt, GameWorld world) { events.add("enemy"); }
        }
        class TestExplosion extends nangorblast.explosion.Explosion implements Updatable {
            TestExplosion() { super(new Position(2, 2)); }
            public void update(double dt, GameWorld world) { events.add("explosion"); }
        }
        var player = new TestPlayer();
        class TestBomb extends nangorblast.bomb.Bomb implements Updatable {
            TestBomb() { super(new Position(2, 2), player); }
            public nangorblast.bomb.BombType type() { return nangorblast.bomb.BombType.NORMAL; }
            public char symbol() { return 'o'; }
            public void update(double dt, GameWorld world) {
                events.add("bomb");
                world.addExplosion(new TestExplosion());
                deactivate();
            }
        }
        var world = new GameWorldImplementation(TestWorlds.create().map(),
                List.of(player), List.of(new TestEnemy()), points -> {});
        world.addBomb(new TestBomb());
        try (var engine = new GameEngine(() -> GameInitializationTest.session(world))) {
            engine.start();
            engine.advance(0.02);
            assertEquals(List.of("player", "enemy", "bomb", "explosion"), events);
            assertTrue(world.bombs().isEmpty());
        }
    }
}
