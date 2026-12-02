package nangorblast.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import nangorblast.block.DestructibleBlock;
import nangorblast.block.IndestructibleBlock;
import nangorblast.model.Position;

class GameMapTest {
    private static GameMap smallMap() {
        Tile[][] tiles = new Tile[2][3];
        for (int y = 0; y < 2; y++) {
            for (int x = 0; x < 3; x++) {
                tiles[y][x] = new Tile(TileType.FLOOR);
            }
        }
        tiles[0][1].setBlock(new IndestructibleBlock(new Position(1, 0)));
        tiles[1][2].setBlock(new DestructibleBlock(new Position(2, 1)));
        return new GameMap(tiles);
    }

    @Test
    void sizeFollowsTiles() {
        GameMap map = smallMap();
        assertEquals(3, map.width());
        assertEquals(2, map.height());
    }

    @Test
    void walkableOnlyInsideAndWithoutBlock() {
        GameMap map = smallMap();
        assertTrue(map.isWalkable(new Position(0, 0)));
        assertFalse(map.isWalkable(new Position(1, 0)));
        assertFalse(map.isWalkable(new Position(-1, 0)));
        assertFalse(map.isWalkable(new Position(3, 0)));
    }

    @Test
    void blockAtIsEmptyOutsideOrOnFloor() {
        GameMap map = smallMap();
        assertTrue(map.blockAt(new Position(1, 0)).isPresent());
        assertTrue(map.blockAt(new Position(0, 0)).isEmpty());
        assertTrue(map.blockAt(new Position(9, 9)).isEmpty());
    }

    @Test
    void removeBlockMakesTileWalkable() {
        GameMap map = smallMap();
        Position p = new Position(2, 1);
        assertFalse(map.isWalkable(p));
        map.removeBlock(p);
        assertTrue(map.isWalkable(p));
        assertTrue(map.blockAt(p).isEmpty());
        map.removeBlock(new Position(50, 50)); // di luar map: diabaikan
    }

    @Test
    void cellAtOutsideThrows() {
        assertThrows(IndexOutOfBoundsException.class, () -> smallMap().cellAt(new Position(0, 2)));
    }

    @Test
    void raggedOrEmptyGridIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new GameMap(new Tile[0][0]));
        Tile[][] ragged = {{new Tile(TileType.FLOOR)}, {new Tile(TileType.FLOOR), new Tile(TileType.FLOOR)}};
        assertThrows(IllegalArgumentException.class, () -> new GameMap(ragged));
        Tile[][] withNull = {{new Tile(TileType.FLOOR), null}};
        assertThrows(IllegalArgumentException.class, () -> new GameMap(withNull));
    }

    @Test
    void spawnCollectionsAreImmutableCopies() {
        GameMap map = smallMap();
        map.setSpawns(new Position(0, 0), List.of(new Position(2, 0)), new Position(0, 1), new Position(1, 1));
        assertThrows(UnsupportedOperationException.class, () -> map.enemySpawns().add(new Position(0, 0)));
        map.setBossArea(Set.of(new Position(0, 1)));
        assertThrows(UnsupportedOperationException.class, () -> map.bossArea().add(new Position(0, 0)));
    }
}
