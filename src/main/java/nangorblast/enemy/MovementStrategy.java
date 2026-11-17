package nangorblast.enemy;

import nangorblast.model.Direction;
import nangorblast.model.GameWorld;

/** Strategy pattern untuk perilaku gerak enemy (Patrol, Chase). */
public interface MovementStrategy {
    /** @return arah langkah berikutnya, atau null jika diam. */
    Direction nextMove(Enemy self, GameWorld world);
}
