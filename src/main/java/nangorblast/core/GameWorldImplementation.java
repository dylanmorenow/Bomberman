package nangorblast.core;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

import nangorblast.bomb.Bomb;
import nangorblast.enemy.Enemy;
import nangorblast.explosion.Explosion;
import nangorblast.map.MapGrid;
import nangorblast.model.Entity;
import nangorblast.model.GameWorld;
import nangorblast.model.Position;
import nangorblast.player.Player;
import nangorblast.powerup.PowerUp;

/**
 * Penyimpanan dunia satu sesi. Mutasi entitas harus memakai withLock;
 * salinan daftar melindungi strukturnya, bukan objek entitas di dalamnya.
 */
public final class GameWorldImplementation implements GameWorld {
    private final ReentrantLock lock = new ReentrantLock();
    private final MapGrid map;
    private final List<Player> players;
    private final EntityRegistry<Enemy> enemies = new EntityRegistry<>();
    private final EntityRegistry<Bomb> bombs = new EntityRegistry<>();
    private final EntityRegistry<Explosion> explosions = new EntityRegistry<>();
    private final EntityRegistry<PowerUp> powerUps = new EntityRegistry<>();
    private final IntConsumer scoreAdder;
    private long detonationCount;

    /** Perubahan skor diteruskan ke sesi yang memiliki world. */
    public GameWorldImplementation(MapGrid map, List<Player> players,
                                   List<Enemy> enemies, IntConsumer scoreAdder) {
        this.map = Objects.requireNonNull(map);
        this.players = List.copyOf(players);
        if (this.players.isEmpty()) {
            throw new IllegalArgumentException("Sesi harus memiliki pemain");
        }
        enemies.forEach(this.enemies::add);
        this.scoreAdder = Objects.requireNonNull(scoreAdder);
    }

    public void withLock(Runnable action) {
        readLocked(() -> {
            action.run();
            return null;
        });
    }

    /** Gunakan untuk membaca beberapa nilai entitas dalam satu kondisi konsisten. */
    public <T> T readLocked(Supplier<T> action) {
        lock.lock();
        try {
            return action.get();
        } finally {
            lock.unlock();
        }
    }

    @Override
    public MapGrid map() {
        return map;
    }

    @Override
    public List<Player> players() {
        return players;
    }

    @Override
    public List<Enemy> enemies() {
        return readLocked(enemies::all);
    }

    @Override
    public List<Bomb> bombs() {
        return readLocked(bombs::all);
    }

    @Override
    public List<Explosion> explosions() {
        return readLocked(explosions::all);
    }

    @Override
    public List<PowerUp> powerUps() {
        return readLocked(powerUps::all);
    }

    @Override
    public void addBomb(Bomb bomb) {
        withLock(() -> bombs.add(bomb));
    }

    @Override
    public void addExplosion(Explosion explosion) {
        withLock(() -> {
            explosions.add(explosion);
            detonationCount++;
        });
    }

    long detonationCount() {
        return detonationCount;
    }

    @Override
    public void addPowerUp(PowerUp powerUp) {
        withLock(() -> powerUps.add(powerUp));
    }

    @Override
    public void addScore(int points) {
        if (points < 0) {
            throw new IllegalArgumentException("Penambahan score tidak boleh negatif");
        }
        withLock(() -> scoreAdder.accept(points));
    }

    @Override
    public boolean isFree(Position position, Entity mover) {
        Objects.requireNonNull(position);
        return readLocked(() -> map.inBounds(position) && map.isWalkable(position)
                && !occupied(players, position, mover)
                && !occupied(enemies.all(), position, mover)
                && !occupied(bombs.all(), position, mover));
    }

    private boolean occupied(List<? extends Entity> entities, Position position, Entity mover) {
        return entities.stream().anyMatch(entity -> entity != mover && entity.isActive()
                && entity.getPosition().equals(position));
    }

    public void removeInactive() {
        withLock(() -> {
            enemies.removeInactive();
            bombs.removeInactive();
            explosions.removeInactive();
            powerUps.removeInactive();
        });
    }
}
