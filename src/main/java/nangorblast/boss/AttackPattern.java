package nangorblast.boss;

import java.util.Set;

import nangorblast.model.GameWorld;
import nangorblast.model.Position;

/** Strategy pattern: satu serangan boss (mis. Fire Breath, Bite, Swoop, Wing Gust). */
public interface AttackPattern {
    boolean canUse(Boss self, GameWorld world);

    /** Tile yang terkena serangan; dikunci saat warning dimulai. */
    Set<Position> targetTiles(Boss self, GameWorld world);

    double durationSeconds(int phase);

    /** true jika boss menjadi rentan setelah serangan ini selesai. */
    boolean makesVulnerable();
}
