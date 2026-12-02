package nangorblast.core;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntConsumer;

import nangorblast.block.Block;
import nangorblast.bomb.NormalBomb;
import nangorblast.enemy.Enemy;
import nangorblast.explosion.Explosion;
import nangorblast.map.MapGrid;
import nangorblast.map.Tile;
import nangorblast.map.TileType;
import nangorblast.model.Position;
import nangorblast.player.Player;

/** Fixture sederhana; bukan loader atau map produksi. */
public final class TestWorlds {
    private TestWorlds() {}

    public static GameWorldImplementation create() {
        return create(List.of(), points -> {});
    }

    static GameWorldImplementation create(List<Enemy> enemies, IntConsumer scoreAdder) {
        return new GameWorldImplementation(new OpenMap(),
                List.of(new Player(1, new Position(1, 1))), enemies, scoreAdder);
    }

    static Explosion explosion(GameWorldImplementation world, int x, int y) {
        var position = new Position(x, y);
        return new Explosion(position, new NormalBomb(position, world.players().getFirst()));
    }

    private static final class OpenMap implements MapGrid {
        public int width() { return 14; }
        public int height() { return 10; }
        public boolean isWalkable(Position p) { return !p.equals(new Position(0, 0)); }
        public Optional<Block> blockAt(Position p) { return Optional.empty(); }
        public Tile cellAt(Position p) { return new Tile(TileType.FLOOR); }
        public void removeBlock(Position p) { }
        public Set<Position> bossArea() { return Set.of(); }
        public Position playerSpawn() { return new Position(1, 1); }
        public List<Position> enemySpawns() { return List.of(); }
        public Position bossSpawn() { return new Position(10, 7); }
        public Position exit() { return new Position(12, 1); }
    }
}
