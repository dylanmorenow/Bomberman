package nangorblast.bomb;

import java.util.concurrent.atomic.AtomicLong;

import nangorblast.explosion.Explosion;
import nangorblast.map.MapGrid;
import nangorblast.model.Direction;
import nangorblast.model.Entity;
import nangorblast.model.GameWorld;
import nangorblast.model.Position;
import nangorblast.model.Updatable;
import nangorblast.player.Player;

public abstract class Bomb extends Entity implements Updatable {
    private static final double KICK_STEP_SECONDS = 0.07;
    private static final AtomicLong NEXT_ID = new AtomicLong();
    private final long id = NEXT_ID.incrementAndGet();
    protected final Player owner;
    protected final int blastRange;
    protected double fuseTime;
    protected boolean exploded;
    protected Direction kickDirection;
    private double kickElapsed;

    public Bomb(Position position, Player owner, int blastRange) {
        super(position);
        this.owner = owner;
        this.blastRange = blastRange;
        this.exploded = false;
        this.kickDirection = null;
    }

    @Override
    public void update(double dt, GameWorld world) {
        if (!isActive() || exploded) {
            return;
        }

        // Simulasikan tendangan hanya sampai fuse berakhir, termasuk ketika tick terlambat.
        kickElapsed += fuseTime > 0.0 ? Math.min(dt, fuseTime) : dt;
        while (kickDirection != null && kickElapsed >= KICK_STEP_SECONDS) {
            kickElapsed -= KICK_STEP_SECONDS;
            Position nextPos = getPosition().move(kickDirection);
            MapGrid map = world.map();

            // Berhenti meluncur jika menabrak batas map, block/dinding, atau entitas lain
            if (!map.inBounds(nextPos) || !map.isWalkable(nextPos) || !world.isFree(nextPos, this)) {
                kickDirection = null;
            } else {
                setPosition(nextPos);
            }
        }

        // Hitung mundur fuse timer real-time
        if (fuseTime > 0.0) {
            fuseTime -= dt;
            if (fuseTime <= 0.0) {
                detonate(world);
            }
        }
    }

    public void kick(Direction dir) {
        if (isActive() && !exploded && kickDirection == null) {
            this.kickDirection = dir;
            kickElapsed = 0;
        }
    }

    public Explosion detonate(GameWorld world) {
        if (exploded || !isActive()) {
            return null;
        }

        exploded = true;
        deactivate();

        // Mengembalikan kapasitas bom ke pemiliknya (F01.2.5)
        if (owner != null) {
            owner.onBombExploded();
        }

        // Membuat ledakan awal dengan chainDepth = 0
        Explosion explosion = new Explosion(getPosition(), this);
        world.addExplosion(explosion);
        return explosion;
    }

    public boolean isExploded() {
        return exploded;
    }

    public Player getOwner() {
        return owner;
    }

    public int getBlastRange() { return blastRange; }
    public long getId() { return id; }
    public double getFuseSeconds() { return fuseTime; }
    public Direction getKickDirection() { return kickDirection; }

    public abstract BombType type();
    public abstract int bossDamage();
    public abstract boolean canDestroyReinforced();

    @Override
    public abstract char symbol();
}
