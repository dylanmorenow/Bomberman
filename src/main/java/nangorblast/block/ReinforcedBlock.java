package nangorblast.block;

import nangorblast.bomb.BombType;
import nangorblast.model.Position;

/** F04.2.3 - Block yang hanya hancur oleh Pumped Bomb (dipakai di Green Garden). */
public class ReinforcedBlock extends Block {
    public ReinforcedBlock(Position position) {
        super(position);
    }

    @Override
    public boolean hitBy(BombType type) {
        boolean destroyed = type == BombType.PUMPED;
        if (destroyed) {
            active = false;
        }
        return destroyed;
    }

    @Override
    public char symbol() {
        return 'R';
    }
}
