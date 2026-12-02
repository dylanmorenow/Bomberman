package nangorblast.core;

import java.util.Objects;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.GameState;
import nangorblast.model.Entity;
import nangorblast.model.Updatable;
import nangorblast.input.Command;

/**
 * Lifecycle dan simulasi F00/F09. Urutan lock selalu monitor engine lalu world;
 * callback gameplay tidak boleh memanggil engine dari thread pemegang lock world.
 */
public final class GameEngine implements AutoCloseable {
    private static final Logger LOG = LoggerFactory.getLogger(GameEngine.class);
    private final SessionFactory sessionFactory;
    private final GameTimer timer = new GameTimer();
    private final BlockingQueue<Command> commands = new ArrayBlockingQueue<>(256);
    private final LongSupplier nanoTime;
    private ScheduledExecutorService scheduler;
    private long loopGeneration;
    private long lastTick;
    private String failureMessage;
    private GameSession session;
    private GameState state = GameState.MENU;
    private boolean closed;

    public GameEngine(SessionFactory sessionFactory) {
        this(sessionFactory, System::nanoTime);
    }

    GameEngine(SessionFactory sessionFactory, LongSupplier nanoTime) {
        this.sessionFactory = Objects.requireNonNull(sessionFactory);
        this.nanoTime = Objects.requireNonNull(nanoTime);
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
        commands.clear();
        failureMessage = null;
        timer.reset();
        try {
            GameSession created = Objects.requireNonNull(sessionFactory.create());
            Objects.requireNonNull(created.world());
            session = created;
            state = GameState.PLAYING;
            lastTick = nanoTime.getAsLong();
            LOG.info("Sesi baru dimulai; timer {} detik", timer.getRemaining());
        } catch (GameInitializationException | RuntimeException failure) {
            stopLoop();
            LOG.warn("Inisialisasi gagal; kembali ke menu", failure);
            throw failure;
        }
    }

    public synchronized void backToMenu() {
        ensureOpen();
        stopLoop();
        commands.clear();
        session = null;
        state = GameState.MENU;
        timer.reset();
        LOG.info("Kembali ke menu");
    }

    /** Input hanya mengantre aksi; false berarti aksi ditolak/full atau game dijeda. */
    public synchronized boolean submit(Command command) {
        Objects.requireNonNull(command);
        return !closed && state == GameState.PLAYING && commands.offer(command);
    }

    public synchronized void pause() {
        ensureOpen();
        if (state == GameState.PLAYING) {
            state = GameState.PAUSED;
            commands.clear();
            LOG.info("Permainan dijeda");
        }
    }

    public synchronized void resume() {
        ensureOpen();
        if (state == GameState.PAUSED) {
            lastTick = nanoTime.getAsLong();
            state = GameState.PLAYING;
            LOG.info("Permainan dilanjutkan");
        }
    }

    /** Mulai worker simulasi setelah start; aman dipanggil lagi tanpa worker ganda. */
    public synchronized void startLoop() {
        ensureOpen();
        if (session == null || (state != GameState.PLAYING && state != GameState.PAUSED)) {
            throw new IllegalStateException("Mulai sesi sebelum menjalankan loop");
        }
        if (scheduler != null) {
            return;
        }
        long generation = ++loopGeneration;
        lastTick = nanoTime.getAsLong();
        scheduler = Executors.newSingleThreadScheduledExecutor(task ->
                new Thread(task, "game-simulation"));
        // Fixed delay tidak menumpuk tick ketika update sesekali berjalan lambat.
        scheduler.scheduleWithFixedDelay(() -> scheduledTick(generation), 0, 20, TimeUnit.MILLISECONDS);
    }

    private synchronized void scheduledTick(long generation) {
        if (closed || generation != loopGeneration) {
            return;
        }
        long now = nanoTime.getAsLong();
        double dt = Math.max(0, (now - lastTick) / 1_000_000_000.0);
        lastTick = now;
        try {
            advance(dt);
        } catch (RuntimeException failure) {
            failureMessage = "Pembaruan permainan gagal: " + failure.getClass().getSimpleName();
            LOG.error("Loop dihentikan setelah kegagalan update", failure);
            backToMenu();
        }
    }

    /** Dipisahkan dari jam worker agar aturan waktu dapat diuji tanpa sleep. */
    synchronized void advance(double dtSeconds) {
        if (!Double.isFinite(dtSeconds) || dtSeconds < 0) {
            throw new IllegalArgumentException("Delta-time tidak valid");
        }
        if (state != GameState.PLAYING) {
            return;
        }
        GameSession current = session;
        var world = current.world();
        world.withLock(() -> {
            // Batas per tick mencegah spam input menunda simulasi dan timer.
            for (int i = 0; i < 64; i++) {
                Command command = commands.poll();
                if (command == null) {
                    break;
                }
                command.execute(world);
                if (session != current || state != GameState.PLAYING) {
                    return;
                }
            }
            update(world.players(), dtSeconds, world);
            update(world.enemies(), dtSeconds, world);
            update(world.bombs(), dtSeconds, world);
            updateExplosions(world, dtSeconds);
            world.removeInactive();
            timer.tick(dtSeconds);
            checkGameOver(current);
        });
    }

    private void update(List<? extends Entity> entities, double dt, GameWorldImplementation world) {
        for (Entity entity : entities) {
            if (entity.isActive() && entity instanceof Updatable updatable) {
                updatable.update(dt, world);
            }
        }
    }

    private void updateExplosions(GameWorldImplementation world, double dt) {
        var existing = world.explosions();
        // Setiap bom aktif dapat menambah paling banyak satu ledakan. Iterasi, tanpa rekursi.
        int limit = existing.size() + world.bombs().size();
        for (int i = 0; i < limit; i++) {
            var explosions = i < existing.size() ? existing : world.explosions();
            if (i >= explosions.size()) {
                break;
            }
            var explosion = explosions.get(i);
            if (explosion.isActive()) {
                explosion.update(dt, world);
            }
        }
    }

    private void checkGameOver(GameSession current) {
        // LOSE diprioritaskan jika syarat menang dan waktu/nyawa habis bersamaan.
        if (timer.isExpired() || current.remainingLives() <= 0) {
            state = GameState.LOSE;
        } else if (current.exitUnlocked() && current.hasReachedExit()) {
            state = GameState.WIN;
            current.awardWinBonus(timer.getRemaining());
        } else {
            return;
        }
        commands.clear();
        stopLoop();
        LOG.info("Permainan berakhir: {}", state);
    }

    private void stopLoop() {
        ++loopGeneration;
        if (scheduler != null) {
            scheduler.shutdownNow();
            scheduler = null;
        }
    }

    public synchronized Optional<String> getFailureMessage() {
        return Optional.ofNullable(failureMessage);
    }

    public synchronized GameState getState() {
        return state;
    }

    public synchronized int getRemainingSeconds() {
        return timer.getRemaining();
    }

    public synchronized GameSnapshot snapshot() {
        int seconds = timer.getRemaining();
        if (session == null) {
            return GameSnapshot.empty(state, seconds);
        }
        return session.world().readLocked(() -> GameSnapshot.capture(state, seconds, session));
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
        stopLoop();
        commands.clear();
        session = null;
        state = GameState.MENU;
        LOG.info("Engine ditutup");
    }
}
