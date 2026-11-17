package nangorblast.player;

import nangorblast.model.Entity;
import nangorblast.model.Position;

/** Player yang dikendalikan pemain. Kerangka saja; detail F01 dikerjakan Dhean. */
public class Player extends Entity {

    public Player(Position spawn) {
        super(spawn);
    }

    @Override
    public char symbol() {
        return 'P';
    }
}
