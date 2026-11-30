package nangorblast.core;

import java.util.List;
import java.util.Optional;
import java.util.function.IntConsumer;

import nangorblast.block.Block;
import nangorblast.enemy.Enemy;
import nangorblast.map.MapGrid;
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
                List.of(new Player(new Position(1, 1))), enemies, scoreAdder);
    }

    private static final class OpenMap implements MapGrid {
        public int width() { return 14; }
        public int height() { return 10; }
        public boolean isWalkable(Position p) { return !p.equals(new Position(0, 0)); }
        public Optional<Block> blockAt(Position p) { return Optional.empty(); }
        public Position playerSpawn() { return new Position(1, 1); }
        public List<Position> enemySpawns() { return List.of(); }
        public Position bossSpawn() { return new Position(10, 7); }
        public Position exit() { return new Position(12, 1); }
    }
}
