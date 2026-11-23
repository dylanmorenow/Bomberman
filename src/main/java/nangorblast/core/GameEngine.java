package nangorblast.core;

import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.GameState;

/** Lifecycle sesi F00. Seluruh transisi diserialkan pada monitor engine. */
public final class GameEngine implements AutoCloseable {
    private static final Logger LOG = LoggerFactory.getLogger(GameEngine.class);
    private final SessionFactory sessionFactory;
    private final GameTimer timer = new GameTimer();
    private GameSession session;
    private GameState state = GameState.MENU;
    private boolean closed;

    public GameEngine(SessionFactory sessionFactory) {
        this.sessionFactory = Objects.requireNonNull(sessionFactory);
    }

    public synchronized void start() throws GameInitializationException {
        ensureOpen();
        if (state != GameState.MENU) {
            throw new IllegalStateException("Kembali ke menu sebelum memulai sesi lain");
        }
        initialize();
    }

    public synchronized void restart() throws GameInitializationException {
        ensureOpen();
        if (session == null) {
            throw new IllegalStateException("Belum ada sesi untuk di-restart");
        }
        initialize();
    }

    private void initialize() throws GameInitializationException {
        session = null;
        state = GameState.MENU;
        timer.reset();
        try {
            GameSession created = Objects.requireNonNull(sessionFactory.create());
            Objects.requireNonNull(created.world());
            session = created;
            state = GameState.PLAYING;
            LOG.info("Sesi baru dimulai; timer {} detik", timer.getRemaining());
        } catch (GameInitializationException | RuntimeException failure) {
            LOG.warn("Inisialisasi gagal; kembali ke menu", failure);
            throw failure;
        }
    }

    public synchronized void backToMenu() {
        ensureOpen();
        session = null;
        state = GameState.MENU;
        timer.reset();
        LOG.info("Kembali ke menu");
    }

    public synchronized GameState getState() {
        return state;
    }

    public synchronized int getRemainingSeconds() {
        return timer.getRemaining();
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("Engine sudah ditutup");
        }
    }

    @Override
    public synchronized void close() {
        if (closed) {
            return;
        }
        closed = true;
        session = null;
        state = GameState.MENU;
        LOG.info("Engine ditutup");
    }
}
