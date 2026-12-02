package nangorblast.bomb;

import nangorblast.model.Position;
import nangorblast.player.Player;

public class NormalBomb extends Bomb {
    private static final double FUSE = 3.0;

    public NormalBomb(Position position, Player owner) {
        super(position, owner, owner.getBlastRange());
        this.fuseTime = FUSE;
    }

    @Override
    public BombType type() {
        return BombType.NORMAL;
    }

    @Override
    public int bossDamage() {
        return 1;
    }

    @Override
    public boolean canDestroyReinforced() {
        return false;
    }

    @Override
    public char symbol() {
        return 'o';
    }
}