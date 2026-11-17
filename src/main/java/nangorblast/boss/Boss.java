package nangorblast.boss;

import nangorblast.enemy.Enemy;
import nangorblast.model.Position;

/** Induk boss (Draco). Detail F05.3 dikerjakan Daghif. */
public abstract class Boss extends Enemy {

    protected Boss(Position position) {
        super(position);
    }

    @Override
    public char symbol() {
        return 'B';
    }
}
