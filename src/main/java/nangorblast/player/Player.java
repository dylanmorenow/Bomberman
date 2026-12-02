package nangorblast.player;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

import nangorblast.bomb.Bomb;
import nangorblast.bomb.BombPlacementException;
import nangorblast.bomb.BombType;
import nangorblast.bomb.NormalBomb;
import nangorblast.bomb.PumpedBomb;
import nangorblast.bomb.RemoteBomb;
import nangorblast.map.MapGrid;
import nangorblast.model.DamageSource;
import nangorblast.model.Damageable;
import nangorblast.model.Direction;
import nangorblast.model.Entity;
import nangorblast.model.GameWorld;
import nangorblast.model.Position;
import nangorblast.model.Updatable;
import nangorblast.powerup.PowerUp;

public class Player extends Entity implements Damageable, Updatable {
    private static final int MAX_LIVES = 5;
    private static final int MAX_BOMB_CAPACITY = 3;
    private static final int MAX_BLAST_RANGE = 5;
    private static final double INVULNERABLE_TIME = 1.5;
    private static final double MAX_SPEED_MULTIPLIER = 2.0;

    private final int playerIndex;
    private final Position spawnPosition;
    private Direction direction;
    private int lives = 3;
    private int bombCapacity = 1;
    private int activeBombs;
    private int blastRange = 1;
    private double speedMultiplier = 1.0;
    private double moveCooldown;
    private double invulnerableTimer;
    private boolean remoteUnlocked;
    private BombType selectedBomb;

    public Player(int index, Position spawn) {
        super(spawn);
        this.playerIndex = index;
        this.spawnPosition = spawn;
        this.direction = Direction.DOWN;
        this.activeBombs = 0;
        this.moveCooldown = 0.0;
        this.invulnerableTimer = 0.0;
        this.remoteUnlocked = false;
        this.selectedBomb = BombType.NORMAL;
    }

    public void move(Direction dir, GameWorld world) {
        if (!isAlive() || !isActive() || moveCooldown > 0.0) {
            return;
        }

        this.direction = dir;
        Position target = getPosition().move(dir);
        MapGrid map = world.map();

        if (!map.inBounds(target) || !map.isWalkable(target)) {
            return;
        }

        for (Bomb bomb : world.bombs()) {
            if (bomb.isActive() && !bomb.isExploded() && bomb.getPosition().equals(target)) {
                tryKick(bomb, dir);
                return;
            }
        }

        if (!world.isFree(target, this)) {
            return;
        }

        setPosition(target);
        moveCooldown = 0.2 / speedMultiplier;

        for (PowerUp powerUp : world.powerUps()) {
            if (powerUp.isActive() && powerUp.getPosition().equals(target)) {
                powerUp.applyTo(this);
                powerUp.deactivate();
            }
        }
    }

    public Bomb placeBomb(GameWorld world) throws BombPlacementException {
        if (!isAlive() || !isActive()) {
            throw new BombPlacementException("Player tidak aktif.");
        }
        if (activeBombs >= bombCapacity) {
            throw new BombPlacementException("Kapasitas bomb sudah penuh.");
        }
        if (selectedBomb == BombType.REMOTE && !remoteUnlocked) {
            throw new BombPlacementException("Remote Detonator belum diperoleh.");
        }

        Position currentPos = getPosition();
        if (!world.map().isWalkable(currentPos)) {
            throw new BombPlacementException("Tile ini tidak dapat ditempati bomb.");
        }
        for (Bomb existing : world.bombs()) {
            if (existing.isActive() && !existing.isExploded() && existing.getPosition().equals(currentPos)) {
                throw new BombPlacementException("Tile sudah ditempati bomb aktif lain.");
            }
        }

        Bomb bomb;
        switch (selectedBomb) {
            case PUMPED -> bomb = new PumpedBomb(currentPos, this);
            case REMOTE -> bomb = new RemoteBomb(currentPos, this);
            default -> bomb = new NormalBomb(currentPos, this);
        }

        activeBombs++;
        world.addBomb(bomb);
        return bomb;
    }

    public void selectBombType(BombType type) {
        if (type == null) {
            return;
        }
        if (type == BombType.REMOTE && !remoteUnlocked) {
            return;
        }
        this.selectedBomb = type;
    }

    public void detonateRemoteBombs(GameWorld world) {
        if (!remoteUnlocked || !isAlive()) {
            return;
        }
        for (Bomb bomb : world.bombs()) {
            if (bomb instanceof RemoteBomb && bomb.isActive() && !bomb.isExploded() && bomb.getOwner() == this) {
                bomb.detonate(world);
            }
        }
    }

    private boolean tryKick(Bomb bomb, Direction dir) {
        if (bomb == null || !bomb.isActive() || bomb.isExploded()) {
            return false;
        }
        bomb.kick(dir);
        return true;
    }

    public void onBombExploded() {
        if (activeBombs > 0) {
            activeBombs--;
        }
    }

    @Override
    public boolean takeDamage(int amount, DamageSource source) {
        if (!isAlive() || !isActive() || isInvulnerable() || amount <= 0) {
            return false;
        }

        lives = Math.max(0, lives - amount);
        if (lives == 0) {
            deactivate();
        } else {
            invulnerableTimer = INVULNERABLE_TIME;
        }
        return true;
    }

    public boolean isAlive() {
        return lives > 0;
    }

    /** Damage yang berhasil langsung memindahkan pemain yang masih hidup. */
    public boolean receiveHit(DamageSource source, GameWorld world) {
        if (!takeDamage(1, source)) {
            return false;
        }
        respawn(world);
        return true;
    }

    public void respawn(GameWorld world) {
        if (!isAlive()) {
            return;
        }

        MapGrid map = world.map();
        Position safePos = spawnPosition;

        if (!map.inBounds(spawnPosition) || !map.isWalkable(spawnPosition) || !world.isFree(spawnPosition, this)) {
            Queue<Position> queue = new ArrayDeque<>();
            Set<Position> visited = new HashSet<>();
            queue.add(spawnPosition);
            visited.add(spawnPosition);

            while (!queue.isEmpty()) {
                Position current = queue.poll();
                for (Direction d : Direction.values()) {
                    Position next = current.move(d);
                    if (map.inBounds(next) && map.isWalkable(next) && visited.add(next)) {
                        if (world.isFree(next, this)) {
                            setPosition(next);
                            return;
                        }
                        queue.add(next);
                    }
                }
            }
            return; // Tidak ada lantai kosong yang terhubung dengan spawn.
        }

        setPosition(safePos);
    }

    public boolean isInvulnerable() {
        return invulnerableTimer > 0.0;
    }

    public int getLives() { return lives; }
    public int getBombCapacity() { return bombCapacity; }
    public int getActiveBombs() { return activeBombs; }
    public int getBlastRange() { return blastRange; }
    public boolean isRemoteUnlocked() { return remoteUnlocked; }
    public BombType getSelectedBomb() { return selectedBomb; }
    public Direction getDirection() { return direction; }

    public void increaseBombCapacity() {
        if (bombCapacity < MAX_BOMB_CAPACITY) {
            bombCapacity++;
        }
    }

    public void increaseBlastRange() {
        if (blastRange < MAX_BLAST_RANGE) {
            blastRange++;
        }
    }

    public void increaseSpeed() {
        speedMultiplier = Math.min(MAX_SPEED_MULTIPLIER, speedMultiplier + 0.5);
    }

    public void unlockRemote() {
        remoteUnlocked = true;
    }

    public void addLife() {
        if (lives < MAX_LIVES) {
            lives++;
        }
    }

    @Override
    public void update(double dt, GameWorld world) {
        if (!isActive()) {
            return;
        }
        if (moveCooldown > 0.0) {
            moveCooldown = Math.max(0.0, moveCooldown - dt);
        }
        if (invulnerableTimer > 0.0) {
            invulnerableTimer = Math.max(0.0, invulnerableTimer - dt);
        }
    }

    @Override
    public char symbol() {
        return playerIndex == 1 ? 'P' : '2';
    }
}
