package nangorblast.boss;

import java.util.Optional;
import java.util.Set;

import nangorblast.model.Direction;
import nangorblast.model.GameWorld;
import nangorblast.model.Position;
import nangorblast.player.Player;

/** Bite Draco: gigit 1 tile di depan (F2: 2 tile); durasi 0.75s; tidak membuat rentan. */
public final class BiteAttack extends AbstractAttackPattern {
    public static final double DURATION = 0.75;
    public static final int PHASE_1_RANGE = 1;
    public static final int PHASE_2_RANGE = 2;

    public BiteAttack() {
        super("Bite");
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
        return castLine(pos, dir, range(self.getCurrentPhase()), self, world);
    }

    @Override
    public Optional<Direction> resolveDirection(Boss self, GameWorld world) {
        return findTarget(self, world).map(p -> directionTo(self.getPosition(), p.getPosition()));
    }

    @Override
    public double durationSeconds(int phase) {
        return DURATION;
    }

    @Override
    public boolean makesVulnerable() {
        return false;
    }

    private Optional<Player> findTarget(Boss self, GameWorld world) {
        return findAlignedPlayer(self, world, range(self.getCurrentPhase()));
    }

    private int range(int phase) {
        return phase >= 2 ? PHASE_2_RANGE : PHASE_1_RANGE;
    }
}
