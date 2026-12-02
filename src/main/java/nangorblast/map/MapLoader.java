package nangorblast.map;

import java.io.IOException;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import nangorblast.model.Position;
import nangorblast.powerup.PowerUpType;

/**
 * Memuat {@link GameMap} dari file teks. Satu baris = satu row (y), satu karakter = satu tile (x).
 *
 * <pre>
 *  .  lantai          #  Indestructible Block   D  Destructible Block   R  Reinforced Block
 *  P  spawn player    E  spawn Normal Enemy      B  spawn Boss           X  exit
 *  +  Bomb Up         f  Fire Up                 s  Speed Up            r  Remote       h  Heart
 * </pre>
 *
 * Baris kosong diabaikan. Loader hanya memeriksa bentuk file; aturan map (ukuran 14x10,
 * kelengkapan spawn, keterjangkauan) diperiksa {@link MapValidator}.
 */
public class MapLoader {
    /** ASUMSI: area Draco = tile tanpa block dalam jarak Manhattan ini dari spawn boss. */
    public static final int BOSS_AREA_RADIUS = 3;

    private final EntityFactory factory;

    public MapLoader(EntityFactory factory) {
        this.factory = Objects.requireNonNull(factory, "factory");
    }

    /** @throws InvalidMapException jika file tidak bisa dibaca atau isinya salah bentuk */
    public GameMap load(String path) throws InvalidMapException {
        List<String> lines;
        try {
            lines = Files.readAllLines(Path.of(path), StandardCharsets.UTF_8);
        } catch (IOException | InvalidPathException e) {
            throw new InvalidMapException("Gagal membaca map: " + path, e);
        }
        return parse(lines);
    }

    public GameMap loadDefault() throws InvalidMapException {
        return parse(defaultRows());
    }

    static List<String> defaultRows() throws InvalidMapException {
        try (var input = MapLoader.class.getResourceAsStream("/maps/green_garden.txt")) {
            if (input == null) {
                throw new InvalidMapException("Map Green Garden tidak tersedia di distribusi");
            }
            var reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8));
            var lines = new ArrayList<String>();
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
            return lines;
        } catch (IOException e) {
            throw new InvalidMapException("Gagal membaca map Green Garden", e);
        }
    }

    public GameMap parse(List<String> lines) throws InvalidMapException {
        List<String> rows = new ArrayList<>();
        for (String line : lines) {
            String row = line.stripTrailing();
            if (!row.isEmpty()) {
                rows.add(row);
            }
        }
        if (rows.isEmpty()) {
            throw new InvalidMapException("File map kosong");
        }

        Spawns spawns = new Spawns();
        Tile[][] tiles = new Tile[rows.size()][];
        for (int y = 0; y < rows.size(); y++) {
            tiles[y] = parseRow(rows.get(y), y, spawns);
            if (tiles[y].length != tiles[0].length) {
                throw new InvalidMapException("Baris " + y + " harus " + tiles[0].length
                        + " karakter seperti baris 0, dapat " + tiles[y].length);
            }
        }

        GameMap map = new GameMap(tiles);
        map.setSpawns(spawns.player, spawns.enemies, spawns.boss, spawns.exit);
        map.setPlacedPowerUps(spawns.powerUps);
        map.setBossArea(spawns.boss == null ? Set.of() : bossAreaAround(map, spawns.boss));
        return map;
    }

    private Tile[] parseRow(String line, int y, Spawns spawns) throws InvalidMapException {
        Tile[] row = new Tile[line.length()];
        for (int x = 0; x < line.length(); x++) {
            Position p = new Position(x, y);
            char c = line.charAt(x);
            if (factory.isBlockSymbol(c)) {
                row[x] = new Tile(TileType.FLOOR, factory.createBlock(c, p));
                continue;
            }
            row[x] = new Tile(c == 'X' ? TileType.EXIT : TileType.FLOOR);
            switch (c) {
                case '.' -> { }
                case 'P' -> spawns.player = once(spawns.player, p, "P (player)");
                case 'E' -> spawns.enemies.add(p);
                case 'B' -> spawns.boss = once(spawns.boss, p, "B (boss)");
                case 'X' -> spawns.exit = once(spawns.exit, p, "X (exit)");
                case '+', 'f', 's', 'r', 'h' -> spawns.powerUps.put(p, factory.createPowerUp(c, p).getType());
                default -> throw new InvalidMapException(
                        "Karakter tidak dikenal '" + c + "' di (" + x + "," + y + ")");
            }
        }
        return row;
    }

    private static Position once(Position existing, Position p, String what) throws InvalidMapException {
        if (existing != null) {
            throw new InvalidMapException(what + " muncul lebih dari sekali: "
                    + existing + " dan " + p);
        }
        return p;
    }

    private static Set<Position> bossAreaAround(GameMap map, Position boss) {
        Set<Position> area = new HashSet<>();
        for (int dy = -BOSS_AREA_RADIUS; dy <= BOSS_AREA_RADIUS; dy++) {
            for (int dx = -BOSS_AREA_RADIUS; dx <= BOSS_AREA_RADIUS; dx++) {
                Position p = new Position(boss.x() + dx, boss.y() + dy);
                if (p.distanceTo(boss) <= BOSS_AREA_RADIUS && map.isWalkable(p)) {
                    area.add(p);
                }
            }
        }
        return area;
    }

    private static final class Spawns {
        Position player;
        Position boss;
        Position exit;
        final List<Position> enemies = new ArrayList<>();
        final Map<Position, PowerUpType> powerUps = new HashMap<>();
    }
}
