package nangorblast.boss;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import nangorblast.bomb.Bomb;
import nangorblast.enemy.Enemy;
import nangorblast.model.Direction;
import nangorblast.model.GameWorld;
import nangorblast.model.Position;
import nangorblast.player.Player;

/** Swoop Draco: menerjang lurus ke posisi player saat warning; durasi 1.0s (F2: 0.5s); membuat rentan. */
public final class SwoopAttack extends AbstractAttackPattern {
    public static final double PHASE_1_DURATION = 1.0;
    public static final double PHASE_2_DURATION = 0.5;
    private static final double EPS = 1e-9;

    private List<Position> path = List.of();
    private int stepIndex;
    private double moveAcc;
    private double stepInterval;
    private boolean blocked;

    public SwoopAttack() {
        super("Swoop");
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
        Position targetPos = target.get().getPosition();
        Direction dir = directionTo(pos, targetPos);
        return castLine(pos, dir, pos.distanceTo(targetPos), self, world);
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

    @Override
    public void onAttackStart(Boss self, GameWorld world, Set<Position> lockedTiles) {
        path = new ArrayList<>(lockedTiles);
        stepIndex = 0;
        moveAcc = 0.0;
        blocked = false;
        double dur = durationSeconds(self.getCurrentPhase());
        stepInterval = path.isEmpty() ? dur : dur / path.size();
    }

    @Override
    public void onAttackTick(Boss self, GameWorld world, Set<Position> lockedTiles, double dtSeconds) {
        if (blocked || path.isEmpty() || stepIndex >= path.size()) {
            return;
        }
        moveAcc += dtSeconds;
        while (moveAcc + EPS >= stepInterval && stepIndex < path.size()) {
            moveAcc = Math.max(0.0, moveAcc - stepInterval);
            Position next = path.get(stepIndex);
            if (!canSwoopTo(next, self, world)) {
                blocked = true;
                break;
            }
            self.setPosition(next);
            stepIndex++;
        }
    }

    // Tidak pakai world.isFree karena tile player tetap boleh ditabrak untuk memicu damage.
    private boolean canSwoopTo(Position pos, Boss self, GameWorld world) {
        if (!canPass(pos, self, world)) {
            return false;
        }
        for (Bomb b : world.bombs()) {
            if (b != null && b.isActive() && pos.equals(b.getPosition())) {
                return false;
            }
        }
        for (Enemy e : world.enemies()) {
            if (e != null && e != self && e.isActive() && pos.equals(e.getPosition())) {
                return false;
            }
        }
        return true;
    }

    private Optional<Player> findTarget(Boss self, GameWorld world) {
        int span = Math.max(world.map().width(), world.map().height());
        return findAlignedPlayer(self, world, span);
    }
}
