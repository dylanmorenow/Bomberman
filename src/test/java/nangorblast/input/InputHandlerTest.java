package nangorblast.input;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import nangorblast.core.GameEngine;
import nangorblast.core.GameInitializationException;
import nangorblast.core.GameSession;
import nangorblast.core.GameWorldImplementation;
import nangorblast.core.TestWorlds;
import nangorblast.model.GameState;

class InputHandlerTest {
    private static final class Keys implements KeySource {
        final ArrayDeque<InputKey> keys;
        int closeCalls;

        Keys(InputKey... keys) { this.keys = new ArrayDeque<>(Arrays.asList(keys)); }
        public Optional<InputKey> pollKey() { return Optional.ofNullable(keys.poll()); }
        public void close() { closeCalls++; }
    }

    private static GameSession newSession() {
        var world = TestWorlds.create();
        return new GameSession() {
            public GameWorldImplementation world() { return world; }
            public int remainingLives() { return 3; }
            public boolean hasReachedExit() { return false; }
            public void awardWinBonus(int secondsLeft) {}
        };
    }

    @Test
    void gameplayIsQueuedAndOnlyRunsOnTheSimulationWorker() throws Exception {
        var called = new CountDownLatch(1);
        var keys = new Keys(InputKey.W);
        try (var engine = new GameEngine(InputHandlerTest::newSession);
             var input = new InputHandler(keys, engine, Map.of(InputKey.W, world -> called.countDown()))) {
            engine.start();
            assertTrue(input.pollOnce());
            assertEquals(1, called.getCount());
            engine.startLoop();
            assertTrue(called.await(5, TimeUnit.SECONDS));
        }
    }

    @Test
    void systemControlsWorkWhileGameplayIsPaused() throws Exception {
        var calls = new AtomicInteger();
        var keys = new Keys(InputKey.ESCAPE, InputKey.W, InputKey.ESCAPE, InputKey.M);
        try (var engine = new GameEngine(InputHandlerTest::newSession);
             var input = new InputHandler(keys, engine,
                     Map.of(InputKey.W, world -> calls.incrementAndGet()))) {
            engine.start();
            input.pollOnce();
            assertEquals(GameState.PAUSED, engine.getState());
            input.pollOnce();
            assertEquals(0, calls.get());
            input.pollOnce();
            assertEquals(GameState.PLAYING, engine.getState());
            input.pollOnce();
            assertEquals(GameState.MENU, engine.getState());
        }
    }

    @Test
    void restartCreatesANewSessionAndFailureReturnsToMenu() throws Exception {
        var attempts = new AtomicInteger();
        var keys = new Keys(InputKey.R, InputKey.R, InputKey.R);
        try (var engine = new GameEngine(() -> {
            if (attempts.incrementAndGet() == 3) {
                throw new GameInitializationException("Map rusak");
            }
            return newSession();
        }); var input = new InputHandler(keys, engine, Map.of())) {
            engine.start();
            input.pollOnce();
            assertEquals(2, attempts.get());
            assertEquals(GameState.PLAYING, engine.getState());
            input.pollOnce();
            assertEquals(GameState.MENU, engine.getState());
            assertTrue(input.getFailureMessage().orElseThrow().contains("Map rusak"));
            input.pollOnce();
            assertEquals(3, attempts.get());
        }
    }

    @Test
    void eofStopsTheEngineAndClosesTheSourceExactlyOnce() throws Exception {
        var keys = new Keys(InputKey.EOF);
        try (var engine = new GameEngine(InputHandlerTest::newSession);
             var input = new InputHandler(keys, engine, Map.of())) {
            engine.start();
            engine.startLoop();
            assertFalse(input.pollOnce());
            assertFalse(input.pollOnce());
            input.close();
            assertEquals(1, keys.closeCalls);
            assertThrows(IllegalStateException.class, engine::start);
            assertThrows(IllegalStateException.class, input::start);
        }
    }

    @Test
    void unboundAndEmptyInputDoNotChangeTheSession() throws Exception {
        try (var engine = new GameEngine(InputHandlerTest::newSession);
             var input = new InputHandler(new Keys(InputKey.Q), engine, Map.of())) {
            engine.start();
            assertTrue(input.pollOnce());
            assertTrue(input.pollOnce());
            assertEquals(GameState.PLAYING, engine.getState());
        }
    }

    @Test
    void systemKeysCannotBeReplacedWithGameplayBindings() {
        try (var engine = new GameEngine(InputHandlerTest::newSession)) {
            for (var key : new InputKey[]{InputKey.ESCAPE, InputKey.R, InputKey.M, InputKey.EOF}) {
                assertThrows(IllegalArgumentException.class, () -> new InputHandler(
                        new Keys(), engine, Map.of(key, world -> {})));
            }
        }
    }

    @Test
    void aFullQueueProducesAnObservableMessage() throws Exception {
        try (var engine = new GameEngine(InputHandlerTest::newSession);
             var input = new InputHandler(new Keys(InputKey.W), engine,
                     Map.of(InputKey.W, world -> {}))) {
            engine.start();
            for (int i = 0; i < 256; i++) {
                assertTrue(engine.submit(world -> {}));
            }
            input.pollOnce();
            assertTrue(input.getFailureMessage().orElseThrow().contains("penuh"));
        }
    }

    @Test
    void inputWorkerPollsWithoutBlockingTheCaller() throws Exception {
        var executed = new CountDownLatch(1);
        var keys = new Keys(InputKey.W);
        try (var engine = new GameEngine(InputHandlerTest::newSession);
             var input = new InputHandler(keys, engine,
                     Map.of(InputKey.W, world -> executed.countDown()))) {
            engine.start();
            engine.startLoop();
            input.start();
            input.start();
            assertTrue(executed.await(5, TimeUnit.SECONDS));
        }
        assertEquals(1, keys.closeCalls);
    }

    @Test
    void inputFailurePausesSimulationAndClosesItsWorker() throws Exception {
        var sourceClosed = new CountDownLatch(1);
        KeySource broken = new KeySource() {
            public Optional<InputKey> pollKey() throws IOException {
                throw new IOException("Terminal terputus");
            }
            public void close() { sourceClosed.countDown(); }
        };
        try (var engine = new GameEngine(InputHandlerTest::newSession);
             var input = new InputHandler(broken, engine, Map.of())) {
            engine.start();
            engine.startLoop();
            input.start();
            assertTrue(sourceClosed.await(5, TimeUnit.SECONDS));
            assertEquals(GameState.PAUSED, engine.getState());
            assertTrue(input.getFailureMessage().orElseThrow().contains("IOException"));
            assertFalse(input.pollOnce());
        }
    }
}
