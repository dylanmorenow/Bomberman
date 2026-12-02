package nangorblast.boss;

import java.util.Optional;
import java.util.Set;

import nangorblast.model.Direction;
import nangorblast.model.GameWorld;
import nangorblast.model.Position;

/** Strategy pattern: satu serangan boss (Fire Breath, Bite, Swoop, Wing Gust). */
public interface AttackPattern {
    boolean canUse(Boss self, GameWorld world);

    /** Tile yang terkena serangan; dikunci saat warning dimulai. */
    Set<Position> targetTiles(Boss self, GameWorld world);

    double durationSeconds(int phase);

    /** true jika boss menjadi rentan setelah serangan ini selesai. */
    boolean makesVulnerable();

    /** Arah hadap boss saat warning dimulai agar sesuai target serangan. */
    default Optional<Direction> resolveDirection(Boss self, GameWorld world) {
        return Optional.empty();
    }

    /** Hook saat transisi WARNING -> ATTACKING (dipakai serangan bergerak seperti Swoop). */
    default void onAttackStart(Boss self, GameWorld world, Set<Position> lockedTiles) {
    }

    /** Hook per tick selama ATTACKING (dipakai serangan bergerak seperti Swoop). */
    default void onAttackTick(Boss self, GameWorld world, Set<Position> lockedTiles, double dtSeconds) {
    }
}
