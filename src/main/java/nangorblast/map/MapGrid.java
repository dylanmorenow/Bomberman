package nangorblast.map;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import nangorblast.block.Block;
import nangorblast.model.Position;

/** KONTRAK BERSAMA. Grid map 14x10 hasil loader (implementasi: Tepan). */
public interface MapGrid extends Grid<Tile> {
    boolean isWalkable(Position p);
    Optional<Block> blockAt(Position p);
    void removeBlock(Position p);
    Position playerSpawn();
    List<Position> enemySpawns();
    Position bossSpawn();
    Set<Position> bossArea();
    Position exit();
}
