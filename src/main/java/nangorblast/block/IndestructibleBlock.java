package nangorblast.block;

import nangorblast.bomb.BombType;
import nangorblast.model.Position;

/** F04.2.1 - Block yang tidak bisa dihancurkan oleh bomb apa pun. */
public class IndestructibleBlock extends Block {
    public IndestructibleBlock(Position position) {
        super(position);
    }

    @Override
    public boolean hitBy(BombType type) {
        return false;
    }

    @Override
    public char symbol() {
        return '#';
    }
}
