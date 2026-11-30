package nangorblast.input;

import java.io.IOException;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.core.GameEngine;
import nangorblast.core.GameInitializationException;
import nangorblast.model.GameState;

/**
 * Input hanya mengantre command gameplay; kontrol sesi dijalankan langsung agar
 * pause/resume tetap diterima saat simulasi berhenti. Handler memiliki KeySource,
 * tetapi engine dan layar tetap dimiliki pemanggil.
 */
public final class InputHandler implements AutoCloseable {
    private static final Logger LOG = LoggerFactory.getLogger(InputHandler.class);
    private static final Set<InputKey> SYSTEM_KEYS = Set.of(
            InputKey.ESCAPE, InputKey.R, InputKey.M, InputKey.EOF);
    private final KeySource source;
    private final GameEngine engine;
    private final Map<InputKey, Command> bindings;
    private ScheduledExecutorService worker;
    private String failureMessage;
    private boolean closed;

    /** Binding aksi player disediakan saat API gameplay produksi sudah tersedia. */
    public InputHandler(KeySource source, GameEngine engine, Map<InputKey, Command> bindings) {
        this.source = Objects.requireNonNull(source);
        this.engine = Objects.requireNonNull(engine);
        this.bindings = Map.copyOf(bindings);
        if (this.bindings.keySet().stream().anyMatch(SYSTEM_KEYS::contains)) {
            throw new IllegalArgumentException("Tombol sistem tidak boleh menjadi command gameplay");
        }
    }

    public synchronized void start() {
        if (closed) {
            throw new IllegalStateException("Input sudah ditutup");
        }
        if (worker != null) {
            return;
        }
        worker = Executors.newSingleThreadScheduledExecutor(task -> new Thread(task, "game-input"));
        worker.scheduleWithFixedDelay(this::pollSafely, 0, 10, TimeUnit.MILLISECONDS);
    }

    /** Satu polling nonblocking; false berarti sumber sudah selesai/ditutup. */
    public synchronized boolean pollOnce() throws IOException {
        if (closed) {
            return false;
        }
        Optional<InputKey> key = source.pollKey();
        if (key.isEmpty()) {
            return true;
        }
        switch (key.get()) {
            case EOF -> {
                engine.close();
                close();
                return false;
            }
            case ESCAPE -> {
                if (engine.getState() == GameState.PLAYING) {
                    engine.pause();
                } else if (engine.getState() == GameState.PAUSED) {
                    engine.resume();
                }
            }
            case M -> engine.backToMenu();
            case R -> restart();
            default -> {
                Command command = bindings.get(key.get());
                if (command != null && !engine.submit(command)
                        && engine.getState() == GameState.PLAYING) {
                    failureMessage = "Antrean input penuh; aksi tidak dijalankan";
                }
            }
        }
        return true;
    }

    private void restart() {
        if (engine.getState() == GameState.MENU) {
            return;
        }
        try {
            engine.restart();
            engine.startLoop();
            failureMessage = null;
        } catch (GameInitializationException failure) {
            failureMessage = "Restart gagal: " + failure.getMessage();
            LOG.warn("Input restart gagal", failure);
        }
    }

    private synchronized void pollSafely() {
        try {
            pollOnce();
        } catch (IOException | RuntimeException failure) {
            failureMessage = "Input gagal: " + failure.getClass().getSimpleName();
            LOG.error("Worker input dihentikan", failure);
            try {
                // Pemain tidak boleh kehilangan kontrol sementara simulasi tetap berjalan.
                engine.pause();
            } catch (IllegalStateException alreadyClosed) {
                LOG.debug("Engine sudah ditutup saat input berhenti");
            }
            try {
                close();
            } catch (IOException closeFailure) {
                LOG.warn("Sumber input gagal ditutup", closeFailure);
            }
        }
    }

    public synchronized Optional<String> getFailureMessage() {
        return Optional.ofNullable(failureMessage);
    }

    @Override
    public synchronized void close() throws IOException {
        if (closed) {
            return;
        }
        closed = true;
        if (worker != null) {
            worker.shutdownNow();
            worker = null;
        }
        source.close();
    }
}
