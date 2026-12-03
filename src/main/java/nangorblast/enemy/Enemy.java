package nangorblast.enemy;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.DamageSource;
import nangorblast.model.Damageable;
import nangorblast.model.Direction;
import nangorblast.model.Entity;
import nangorblast.model.GameWorld;
import nangorblast.model.Position;
import nangorblast.model.Updatable;
import nangorblast.player.Player;

/** Induk Normal Enemy dan Boss (F05). */
public abstract class Enemy extends Entity implements Updatable, Damageable {
    private static final Logger log = LoggerFactory.getLogger(Enemy.class);

    protected int health;
    protected double speed;
    protected int scoreValue;
    protected Direction direction = Direction.DOWN;

    private final List<EnemyObserver> observers = new ArrayList<>();
    private final Position spawnPosition;
    private boolean defeatedNotified;

    protected Enemy(Position position) {
        this(position, 1, 1.0, 100);
    }

    protected Enemy(Position position, int health, double speed, int scoreValue) {
        super(Objects.requireNonNull(position, "Posisi enemy tidak boleh null"));
        if (health <= 0) {
            throw new IllegalArgumentException("Health awal harus positif");
        }
        if (!Double.isFinite(speed) || speed < 0) {
            throw new IllegalArgumentException("Kecepatan tidak valid");
        }
        if (scoreValue < 0) {
            throw new IllegalArgumentException("Score tidak boleh negatif");
        }
        this.health = health;
        this.speed = speed;
        this.scoreValue = scoreValue;
        this.spawnPosition = position;
    }

    public int getHealth() { return health; }
    public double getSpeed() { return speed; }
    public int getScoreValue() { return scoreValue; }
    public Direction getDirection() { return direction; }
    public Position getSpawnPosition() { return spawnPosition; }
    public void setDirection(Direction direction) { this.direction = Objects.requireNonNull(direction); }
    public boolean isAlive() { return active && health > 0; }

    public void addObserver(EnemyObserver observer) {
        Objects.requireNonNull(observer, "Observer tidak boleh null");
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void removeObserver(EnemyObserver observer) {
        observers.remove(observer);
    }

    @Override
    public boolean takeDamage(int amount, DamageSource source) {
        if (!isAlive() || amount <= 0 || source == null) {
            return false;
        }
        health = Math.max(0, health - amount);
        log.info("{} kena {} damage ({}), sisa HP={}", getClass().getSimpleName(), amount, source, health);
        if (health == 0) {
            deactivate();
            notifyDefeated();
        }
        return true;
    }

    protected void checkContactDamage(GameWorld world) {
        if (!isAlive() || world == null) {
            return;
        }
        for (Player player : world.players()) {
            if (player != null && player.isActive()
                    && position.equals(player.getPosition())) {
                player.receiveHit(DamageSource.ENEMY_CONTACT, world);
            }
        }
    }

    /** Pastikan notifikasi kekalahan hanya terkirim sekali ke semua observer. */
    protected final void notifyDefeated() {
        if (defeatedNotified) {
            return;
        }
        defeatedNotified = true;
        log.info("{} kalah (+{} score)", getClass().getSimpleName(), scoreValue);
        for (EnemyObserver obs : List.copyOf(observers)) {
            obs.onEnemyDefeated(this);
        }
    }
}
