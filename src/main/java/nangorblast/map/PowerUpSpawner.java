package nangorblast.map;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;

import nangorblast.block.DestructibleBlock;
import nangorblast.model.Direction;
import nangorblast.model.Position;
import nangorblast.powerup.PowerUp;
import nangorblast.powerup.PowerUpType;

public final class PowerUpSpawner {
    private PowerUpSpawner() { }

    public static void assignCrateDrops(MapGrid map, RandomGenerator random) {
        PowerUpType[] types = PowerUpType.values();
        for (int y = 0; y < map.height(); y++) {
            for (int x = 0; x < map.width(); x++) {
                var block = map.blockAt(new Position(x, y)).orElse(null);
                if (block instanceof DestructibleBlock crate && random.nextDouble() < 0.30) {
                    crate.setHiddenPowerUp(types[random.nextInt(types.length)]);
                }
            }
        }
    }

    /** Sediakan Remote Detonator di lantai terdekat di luar titik spawn/exit. */
    public static Optional<PowerUp> guaranteedRemote(GameMap map) {
        Set<Position> reserved = new HashSet<>(map.enemySpawns());
        reserved.addAll(map.placedPowerUps().keySet());
        reserved.add(map.bossSpawn());
        reserved.add(map.exit());
        Position start = map.playerSpawn();
        var visited = new HashSet<Position>();
        var queue = new ArrayDeque<Position>();
        visited.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            Position tile = queue.remove();
            if (!tile.equals(start) && map.isWalkable(tile) && !reserved.contains(tile)) {
                return Optional.of(new PowerUp(tile, PowerUpType.REMOTE_DETONATOR));
            }
            for (Direction direction : Direction.values()) {
                Position next = tile.move(direction);
                if (map.inBounds(next) && !MapValidator.isPermanentWall(map, next) && visited.add(next)) {
                    queue.add(next);
                }
            }
        }
        return Optional.empty();
    }
}
