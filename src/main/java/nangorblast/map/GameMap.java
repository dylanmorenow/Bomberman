package nangorblast.map;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import nangorblast.block.Block;
import nangorblast.model.Position;
import nangorblast.powerup.PowerUpType;

/**
 * Implementasi {@link MapGrid}: array 2D {@link Tile} (indeks [y][x]).
 *
 * <p>Objek ini mutable (block bisa dihapus) dan tidak thread-safe; akses selalu lewat
 * lock GameWorld. Ukuran standar 14x10 dicek {@link MapValidator}, bukan konstruktor,
 * supaya map hasil parse yang salah ukuran tetap bisa dilaporkan dengan pesan jelas.
 * Spawn dan exit bernilai {@code null} sampai {@link #setSpawns} dipanggil.
 */
public class GameMap implements MapGrid {
    public static final int WIDTH = 14;
    public static final int HEIGHT = 10;

    private final Tile[][] tiles;
    private Position playerSpawn;
    private List<Position> enemySpawns = List.of();
    private Position bossSpawn;
    private Set<Position> bossArea = Set.of();
    private Position exit;
    private Map<Position, PowerUpType> placedPowerUps = Map.of();

    /**
     * @throws IllegalArgumentException jika grid kosong, tidak persegi panjang, atau berisi tile null
     */
    public GameMap(Tile[][] tiles) {
        Objects.requireNonNull(tiles, "tiles");
        if (tiles.length == 0 || tiles[0] == null || tiles[0].length == 0) {
            throw new IllegalArgumentException("Grid tidak boleh kosong");
        }
        int w = tiles[0].length;
        this.tiles = new Tile[tiles.length][];
        for (int y = 0; y < tiles.length; y++) {
            if (tiles[y] == null || tiles[y].length != w) {
                throw new IllegalArgumentException("Baris " + y + " tidak sepanjang baris 0 (" + w + ")");
            }
            for (int x = 0; x < w; x++) {
                if (tiles[y][x] == null) {
                    throw new IllegalArgumentException("Tile null di (" + x + "," + y + ")");
                }
            }
            this.tiles[y] = tiles[y].clone();
        }
    }

    public void setSpawns(Position player, List<Position> enemies, Position boss, Position exit) {
        this.playerSpawn = player;
        this.enemySpawns = List.copyOf(enemies);
        this.bossSpawn = boss;
        this.exit = exit;
    }

    public void setBossArea(Set<Position> area) {
        this.bossArea = Set.copyOf(area);
    }

    void setPlacedPowerUps(Map<Position, PowerUpType> powerUps) {
        placedPowerUps = Map.copyOf(powerUps);
    }

    public Map<Position, PowerUpType> placedPowerUps() {
        return placedPowerUps;
    }

    @Override
    public int width() {
        return tiles[0].length;
    }

    @Override
    public int height() {
        return tiles.length;
    }

    @Override
    public Tile cellAt(Position p) {
        if (!inBounds(p)) {
            throw new IndexOutOfBoundsException("Di luar map: " + p);
        }
        return tiles[p.y()][p.x()];
    }

    @Override
    public boolean isWalkable(Position position) {
        return inBounds(position) && cellAt(position).isWalkable();
    }

    @Override
    public Optional<Block> blockAt(Position position) {
        return inBounds(position) ? cellAt(position).getBlock() : Optional.empty();
    }

    @Override
    public void removeBlock(Position position) {
        if (inBounds(position)) {
            cellAt(position).setBlock(null);
        }
    }

    @Override
    public Position playerSpawn() {
        return playerSpawn;
    }

    @Override
    public List<Position> enemySpawns() {
        return enemySpawns;
    }

    @Override
    public Position bossSpawn() {
        return bossSpawn;
    }

    @Override
    public Set<Position> bossArea() {
        return bossArea;
    }

    @Override
    public Position exit() {
        return exit;
    }
}
