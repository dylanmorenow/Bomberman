package nangorblast.bomb;

import nangorblast.model.Position;
import nangorblast.player.Player;

public class RemoteBomb extends Bomb {

    public RemoteBomb(Position position, Player owner) {
        super(position, owner, owner.getBlastRange());
        this.fuseTime = 0.0; // Tanpa fuse, hanya meledak lewat DETONATE atau chain explosion
    }

    @Override
    public BombType type() {
        return BombType.REMOTE;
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
        return '@';
    }
}
