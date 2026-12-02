package nangorblast.map;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import nangorblast.block.IndestructibleBlock;
import nangorblast.powerup.PowerUpType;
import nangorblast.model.Position;

/** F00.3 - Validasi map sebelum sesi PLAYING dibuka. */
public class MapValidator {

    /** @throws InvalidMapException dengan pesan yang menjelaskan aturan yang dilanggar */
    public void validate(GameMap map) throws InvalidMapException {
        checkSize(map);
        checkSpawns(map);
        checkBlocks(map);
        checkReachable(map);
        if (!map.placedPowerUps().containsValue(PowerUpType.REMOTE_DETONATOR)
                && PowerUpSpawner.guaranteedRemote(map).isEmpty()) {
            throw new InvalidMapException("Tidak ada lantai terjangkau untuk Remote Detonator");
        }
    }

    private void checkBlocks(GameMap map) throws InvalidMapException {
        var missing = new TreeSet<>(Set.of('#', 'D', 'R'));
        for (int y = 0; y < map.height(); y++) {
            for (int x = 0; x < map.width(); x++) {
                map.blockAt(new Position(x, y)).ifPresent(block -> missing.remove(block.symbol()));
            }
        }
        if (!missing.isEmpty()) {
            throw new InvalidMapException("Map Green Garden memerlukan block berikut: " + missing);
        }
    }

    private void checkSize(GameMap map) throws InvalidMapException {
        if (map.width() != GameMap.WIDTH || map.height() != GameMap.HEIGHT) {
            throw new InvalidMapException("Ukuran map harus " + GameMap.WIDTH + "x" + GameMap.HEIGHT
                    + ", dapat " + map.width() + "x" + map.height());
        }
    }

    private void checkSpawns(GameMap map) throws InvalidMapException {
        require(map.playerSpawn(), "spawn player (P)");
        require(map.bossSpawn(), "spawn boss (B)");
        require(map.exit(), "exit (X)");

        Set<Position> used = new HashSet<>();
        for (Position p : allSpawns(map)) {
            if (!map.inBounds(p)) {
                throw new InvalidMapException("Spawn di luar map: " + p);
            }
            if (!map.isWalkable(p)) {
                throw new InvalidMapException("Spawn tertutup block: " + p);
            }
            if (!used.add(p)) {
                throw new InvalidMapException("Dua spawn menempati tile yang sama: " + p);
            }
        }
        if (map.enemySpawns().size() != 5) {
            throw new InvalidMapException("Map harus punya tepat 5 spawn Normal Enemy");
        }
        if (map.cellAt(map.exit()).getType() != TileType.EXIT) {
            throw new InvalidMapException("Tile exit bukan bertipe EXIT: " + map.exit());
        }
    }

    /**
     * Semua spawn dan exit harus terjangkau dari spawn player. Block yang bisa dihancurkan
     * dianggap bisa dilalui; hanya Indestructible Block yang menjadi dinding permanen.
     */
    private void checkReachable(GameMap map) throws InvalidMapException {
        var targets = allSpawns(map);
        targets.addAll(map.placedPowerUps().keySet());
        for (Position p : targets) {
            if (!p.equals(map.playerSpawn()) && Pathfinder.firstStep(map.playerSpawn(), p,
                    tile -> map.inBounds(tile) && !isPermanentWall(map, tile)).isEmpty()) {
                throw new InvalidMapException("Tidak terjangkau dari spawn player: " + p);
            }
        }
    }

    static boolean isPermanentWall(GameMap map, Position p) {
        return map.blockAt(p).filter(b -> b instanceof IndestructibleBlock).isPresent();
    }

    private static List<Position> allSpawns(GameMap map) {
        List<Position> all = new ArrayList<>();
        all.add(map.playerSpawn());
        all.addAll(map.enemySpawns());
        all.add(map.bossSpawn());
        all.add(map.exit());
        return all;
    }

    private static void require(Position p, String what) throws InvalidMapException {
        if (p == null) {
            throw new InvalidMapException("Map tidak punya " + what);
        }
    }
}
