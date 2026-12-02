package nangorblast.bomb;

import nangorblast.core.GameWorld;
import nangorblast.model.Position;
import nangorblast.player.Player;

public class RemoteBomb extends Bomb {

    public RemoteBomb(Position position, Player owner) {
        super(position, owner, owner.getBlastRange());
        this.fuseTime = 0.0; // Tanpa fuse, hanya meledak lewat DETONATE atau chain explosion
    }

    @Override
    public void update(double dt, GameWorld world) {
        // Tetap memanggil super.update agar fitur Bomb Kick tetap jalan,
        // namun karena fuseTime = 0.0, bom tidak akan meledak sendiri.
        super.update(dt, world);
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