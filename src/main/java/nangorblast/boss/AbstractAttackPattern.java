package nangorblast.boss;

import java.util.LinkedHashSet;
import java.util.Optional;

import nangorblast.map.MapGrid;
import nangorblast.model.Direction;
import nangorblast.model.GameWorld;
import nangorblast.model.Position;
import nangorblast.player.Player;

/** Helper bersama untuk pola serangan boss (cari player & raycast garis lurus). */
abstract class AbstractAttackPattern implements AttackPattern {
    private final String name;

    protected AbstractAttackPattern(String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return name;
    }

    protected boolean canPass(Position pos, Boss self, GameWorld world) {
        MapGrid map = world.map();
        return pos.x() >= 0 && pos.x() < map.width()
                && pos.y() >= 0 && pos.y() < map.height()
                && map.isWalkable(pos)
                && map.blockAt(pos).isEmpty()
                && self.isWithinBossArea(pos);
    }

    protected Optional<Player> findNearestPlayer(Boss self, GameWorld world) {
        Position bossPos = self.getPosition();
        Player nearest = null;
        int bestDist = Integer.MAX_VALUE;
        for (Player p : world.players()) {
            if (p == null || !p.isActive()) {
                continue;
            }
            int dist = bossPos.distanceTo(p.getPosition());
            if (dist < bestDist) {
                bestDist = dist;
                nearest = p;
            }
        }
        return Optional.ofNullable(nearest);
    }

    /** Cari player aktif terdekat di baris/kolom sama dalam jarak maxDist tanpa terhalang block. */
    protected Optional<Player> findAlignedPlayer(Boss self, GameWorld world, int maxDist) {
        Position bossPos = self.getPosition();
        Player nearest = null;
        int bestDist = Integer.MAX_VALUE;
        for (Player p : world.players()) {
            if (p == null || !p.isActive()) {
                continue;
            }
            Position pos = p.getPosition();
            boolean sameAxis = pos.x() == bossPos.x() || pos.y() == bossPos.y();
            int dist = bossPos.distanceTo(pos);
            if (!sameAxis || dist <= 0 || dist > maxDist || dist >= bestDist) {
                continue;
            }
            Direction dir = directionTo(bossPos, pos);
            if (isLineClear(bossPos, pos, dir, self, world)) {
                bestDist = dist;
                nearest = p;
            }
        }
        return Optional.ofNullable(nearest);
    }

    private boolean isLineClear(Position from, Position to, Direction dir, Boss self, GameWorld world) {
        Position cur = from;
        int steps = from.distanceTo(to);
        for (int i = 0; i < steps; i++) {
            cur = cur.move(dir);
            if (!canPass(cur, self, world)) {
                return false;
            }
        }
        return cur.equals(to);
    }

    protected Direction directionTo(Position from, Position to) {
        int dx = to.x() - from.x();
        int dy = to.y() - from.y();
        if (Math.abs(dx) >= Math.abs(dy)) {
            return dx >= 0 ? Direction.RIGHT : Direction.LEFT;
        }
        return dy >= 0 ? Direction.DOWN : Direction.UP;
    }

    /** Raycast lurus dari start ke arah dir sampai maxSteps; berhenti saat kena block/batas. */
    protected LinkedHashSet<Position> castLine(Position start, Direction dir, int maxSteps,
                                               Boss self, GameWorld world) {
        LinkedHashSet<Position> tiles = new LinkedHashSet<>();
        Position cur = start;
        for (int i = 0; i < maxSteps; i++) {
            cur = cur.move(dir);
            if (!canPass(cur, self, world)) {
                break;
            }
            tiles.add(cur);
        }
        return tiles;
    }
}
