package nangorblast.map;

import java.util.List;
import java.util.Optional;

import nangorblast.block.Block;
import nangorblast.model.Position;

/** KONTRAK BERSAMA. Grid map 14x10 hasil loader (implementasi: Tepan). */
public interface MapGrid {
    int width();
    int height();
    boolean isWalkable(Position position);
    Optional<Block> blockAt(Position position);

    Position playerSpawn();
    List<Position> enemySpawns();
    Position bossSpawn();
    Position exit();
}
