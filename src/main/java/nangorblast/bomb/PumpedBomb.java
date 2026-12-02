package nangorblast.bomb;

import nangorblast.model.Position;
import nangorblast.player.Player;

public class PumpedBomb extends Bomb {
    private static final double FUSE = 4.5;
    private static final int RANGE_BONUS = 2;
    private static final int MAX_RANGE = 7;

    public PumpedBomb(Position position, Player owner) {
        super(position, owner, Math.min(MAX_RANGE, owner.getBlastRange() + RANGE_BONUS));
        this.fuseTime = FUSE;
    }

    @Override
    public BombType type() {
        return BombType.PUMPED;
    }

    @Override
    public int bossDamage() {
        return 2;
    }

    @Override
    public boolean canDestroyReinforced() {
        return true;
    }

    @Override
    public char symbol() {
        return 'O';
    }
}