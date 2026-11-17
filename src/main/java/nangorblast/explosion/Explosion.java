package nangorblast.explosion;

import nangorblast.model.Entity;
import nangorblast.model.Position;

/** Ledakan bomb. Kerangka saja; detail F03 dikerjakan Dhean. */
public class Explosion extends Entity {

    public Explosion(Position center) {
        super(center);
    }

    @Override
    public char symbol() {
        return '*';
    }
}
