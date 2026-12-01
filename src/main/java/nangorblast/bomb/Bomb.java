package nangorblast.bomb;

import nangorblast.model.Entity;
import nangorblast.model.Position;
import nangorblast.player.Player;

/** Induk semua jenis bomb. Detail fuse dan ledakan dikerjakan Dhean. */
public abstract class Bomb extends Entity {
    protected final Player owner;

    protected Bomb(Position position, Player owner) {
        super(position);
        this.owner = owner;
    }

    public Player getOwner() { return owner; }
    public void stefan() {}

    public abstract BombType type();
}
