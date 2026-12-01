package nangorblast.boss;

import java.util.Optional;
import java.util.Set;

import nangorblast.model.Direction;
import nangorblast.model.GameWorld;
import nangorblast.model.Position;
import nangorblast.player.Player;

/** Fire Breath Draco: semburan api lurus 1 baris/kolom; durasi 1.0s (F2: 0.5s); membuat rentan. */
public final class FireBreathAttack extends AbstractAttackPattern {
    public static final double PHASE_1_DURATION = 1.0;
    public static final double PHASE_2_DURATION = 0.5;

    public FireBreathAttack() {
        super("Fire Breath");
    }

    @Override
    public boolean canUse(Boss self, GameWorld world) {
        return findTarget(self, world).isPresent();
    }

    @Override
    public Set<Position> targetTiles(Boss self, GameWorld world) {
        Optional<Player> target = findTarget(self, world);
        if (target.isEmpty()) {
            return Set.of();
        }
        Position pos = self.getPosition();
        Direction dir = directionTo(pos, target.get().getPosition());
        int span = Math.max(world.map().width(), world.map().height());
        return castLine(pos, dir, span, self, world);
    }

    @Override
    public Optional<Direction> resolveDirection(Boss self, GameWorld world) {
        return findTarget(self, world).map(p -> directionTo(self.getPosition(), p.getPosition()));
    }

    @Override
    public double durationSeconds(int phase) {
        return phase >= 2 ? PHASE_2_DURATION : PHASE_1_DURATION;
    }

    @Override
    public boolean makesVulnerable() {
        return true;
    }

    private Optional<Player> findTarget(Boss self, GameWorld world) {
        int span = Math.max(world.map().width(), world.map().height());
        return findAlignedPlayer(self, world, span);
    }
}
