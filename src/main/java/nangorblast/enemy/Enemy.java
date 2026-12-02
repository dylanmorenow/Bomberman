package nangorblast.enemy;

import nangorblast.model.Entity;
import nangorblast.model.Position;

/** Induk Normal Enemy dan Boss. Detail F05 dikerjakan Daghif. */
public abstract class Enemy extends Entity {

    protected Enemy(Position position) {
        super(position);
    }

    /** Poin yang diberikan saat enemy ini kalah (F08). Nilainya ditentukan tiap jenis enemy. */
    public abstract int getScoreValue();
}
