package nangorblast.boss;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

import nangorblast.model.Direction;
import nangorblast.model.GameWorld;
import nangorblast.model.Position;

/** Wing Gust Draco: area sekitar 8 tile (F2: 24 tile radius 2); durasi 1.0s; tidak membuat rentan. */
public final class WingGustAttack extends AbstractAttackPattern {
    public static final double DURATION = 1.0;
    public static final int PHASE_1_RADIUS = 1;
    public static final int PHASE_2_RADIUS = 2;

    public WingGustAttack() {
        super("Wing Gust");
    }

    @Override
    public boolean canUse(Boss self, GameWorld world) {
        Set<Position> area = targetTiles(self, world);
        return world.players().stream().anyMatch(player -> player.isAlive() && area.contains(player.getPosition()));
    }

    @Override
    public Set<Position> targetTiles(Boss self, GameWorld world) {
        Position center = self.getPosition();
        int r = self.getCurrentPhase() >= 2 ? PHASE_2_RADIUS : PHASE_1_RADIUS;
        Set<Position> tiles = new LinkedHashSet<>();
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                if (dx == 0 && dy == 0) {
                    continue;
                }
                Position p = new Position(center.x() + dx, center.y() + dy);
                if (canPass(p, self, world)) {
                    tiles.add(p);
                }
            }
        }
        return tiles;
    }

    @Override
    public Optional<Direction> resolveDirection(Boss self, GameWorld world) {
        return findNearestPlayer(self, world).map(p -> directionTo(self.getPosition(), p.getPosition()));
    }

    @Override
    public double durationSeconds(int phase) {
        return DURATION;
    }

    @Override
    public boolean makesVulnerable() {
        return false;
    }
}
