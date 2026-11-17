package nangorblast.powerup;

import nangorblast.model.Entity;
import nangorblast.model.Position;

/** Item Power-Up di map. Detail F06 dikerjakan Tepan. */
public class PowerUp extends Entity {
    private final PowerUpType type;

    public PowerUp(Position position, PowerUpType type) {
        super(position);
        this.type = type;
    }

    public PowerUpType getType() { return type; }

    @Override
    public char symbol() {
        return switch (type) {
            case BOMB_UP -> '+';
            case FIRE_UP -> 'f';
            case SPEED_UP -> 's';
            case REMOTE_DETONATOR -> 'r';
            case HEART -> 'h';
        };
    }
}
