package nangorblast.map;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import nangorblast.block.IndestructibleBlock;
import nangorblast.model.Direction;
import nangorblast.model.Position;

/** F00.3 - Validasi map sebelum sesi PLAYING dibuka. */
public class MapValidator {

    /** @throws InvalidMapException dengan pesan yang menjelaskan aturan yang dilanggar */
    public void validate(GameMap map) throws InvalidMapException {
        checkSize(map);
        checkSpawns(map);
        checkReachable(map);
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
        if (map.cellAt(map.exit()).getType() != TileType.EXIT) {
            throw new InvalidMapException("Tile exit bukan bertipe EXIT: " + map.exit());
        }
    }

    /**
     * Semua spawn dan exit harus terjangkau dari spawn player. Block yang bisa dihancurkan
     * dianggap bisa dilalui; hanya Indestructible Block yang menjadi dinding permanen.
     * TODO: ganti BFS ini dengan Pathfinder{@code <Tile>} milik Daghif setelah tersedia.
     */
    private void checkReachable(GameMap map) throws InvalidMapException {
        Set<Position> reached = new HashSet<>();
        Deque<Position> queue = new ArrayDeque<>();
        reached.add(map.playerSpawn());
        queue.add(map.playerSpawn());
        while (!queue.isEmpty()) {
            Position current = queue.poll();
            for (Direction d : Direction.values()) {
                Position next = current.move(d);
                if (map.inBounds(next) && !isPermanentWall(map, next) && reached.add(next)) {
                    queue.add(next);
                }
            }
        }
        for (Position p : allSpawns(map)) {
            if (!reached.contains(p)) {
                throw new InvalidMapException("Tidak terjangkau dari spawn player: " + p);
            }
        }
    }

    private static boolean isPermanentWall(GameMap map, Position p) {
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
