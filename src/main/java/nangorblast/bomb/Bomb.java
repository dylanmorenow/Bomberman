package nangorblast.bomb;

import nangorblast.core.GameWorld;
import nangorblast.explosion.Explosion;
import nangorblast.map.MapGrid;
import nangorblast.model.Direction;
import nangorblast.model.Entity;
import nangorblast.model.Position;
import nangorblast.player.Player;

public abstract class Bomb extends Entity {
    protected Player owner;
    protected int blastRange;
    protected double fuseTime;
    protected boolean exploded;
    protected Direction kickDirection;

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

        // B02: Penanganan pergerakan akibat Bomb Kick jika bom sedang meluncur
        if (kickDirection != null) {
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
        if (isActive() && !exploded) {
            this.kickDirection = dir;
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
        Explosion explosion = new Explosion(getPosition(), this, 0);
        world.addExplosion(explosion);
        return explosion;
    }

    public boolean isExploded() {
        return exploded;
    }

    public Player getOwner() {
        return owner;
    }

    public abstract BombType type();
    public abstract int bossDamage();
    public abstract boolean canDestroyReinforced();

    @Override
    public abstract char symbol();
}