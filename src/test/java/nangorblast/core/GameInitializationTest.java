package nangorblast.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import nangorblast.explosion.Explosion;
import nangorblast.model.GameState;
import nangorblast.model.Position;

class GameInitializationTest {
    static GameSession session(GameWorldImplementation world) {
        return new GameSession() {
            public GameWorldImplementation world() { return world; }
            public int remainingLives() { return 3; }
            public boolean hasReachedExit() { return false; }
            public void awardWinBonus(int secondsLeft) {}
        };
    }

    @Test
    void restartCreatesANewWorldInsteadOfReusingOldEntities() throws Exception {
        var latest = new AtomicReference<GameWorldImplementation>();
        var created = new AtomicInteger();
        try (var engine = new GameEngine(() -> {
            created.incrementAndGet();
            var world = TestWorlds.create();
            latest.set(world);
            return session(world);
        })) {
            assertEquals(GameState.MENU, engine.getState());
            engine.start();
            var first = latest.get();
            first.addExplosion(new Explosion(new Position(2, 2)));
            engine.restart();
            assertNotSame(first, latest.get());
            assertTrue(latest.get().explosions().isEmpty());
            assertEquals(2, created.get());
            assertEquals(300, engine.getRemainingSeconds());
            assertEquals(GameState.PLAYING, engine.getState());
        }
    }

    @Test
    void failedRestartDiscardsTheOldSessionAndAllowsRetry() throws Exception {
        var attempts = new AtomicInteger();
        try (var engine = new GameEngine(() -> {
            if (attempts.incrementAndGet() == 2) {
                throw new GameInitializationException("Map tidak valid");
            }
            return session(TestWorlds.create());
        })) {
            engine.start();
            assertThrows(GameInitializationException.class, engine::restart);
            assertEquals(GameState.MENU, engine.getState());
            assertThrows(IllegalStateException.class, engine::restart);
            engine.start();
            assertEquals(GameState.PLAYING, engine.getState());
        }
    }

    @Test
    void missingOrInvalidSessionDoesNotEnterPlaying() {
        try (var engine = new GameEngine(() -> { throw new GameInitializationException("Gagal"); })) {
            assertThrows(GameInitializationException.class, engine::start);
            assertEquals(GameState.MENU, engine.getState());
        }
        try (var engine = new GameEngine(() -> null)) {
            assertThrows(NullPointerException.class, engine::start);
            assertEquals(GameState.MENU, engine.getState());
        }
    }

    @Test
    void menuAndCloseHaveExplicitLifecycle() throws Exception {
        var engine = new GameEngine(() -> session(TestWorlds.create()));
        assertThrows(IllegalStateException.class, engine::restart);
        engine.start();
        assertThrows(IllegalStateException.class, engine::start);
        engine.backToMenu();
        assertEquals(GameState.MENU, engine.getState());
        engine.start();
        engine.close();
        engine.close();
        assertEquals(GameState.MENU, engine.getState());
        assertThrows(IllegalStateException.class, engine::start);
        assertThrows(IllegalStateException.class, engine::backToMenu);
    }
}
