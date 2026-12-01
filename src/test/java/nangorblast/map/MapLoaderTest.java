package nangorblast.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;

import org.junit.jupiter.api.Test;

import nangorblast.block.DestructibleBlock;
import nangorblast.block.IndestructibleBlock;
import nangorblast.block.ReinforcedBlock;
import nangorblast.model.Position;

class MapLoaderTest {
    private final MapLoader loader = new MapLoader(new EntityFactory());

    @Test
    void loadsGreenGardenFromFile() throws InvalidMapException {
        GameMap map = loader.load(MapTestSupport.GREEN_GARDEN);
        assertEquals(14, map.width());
        assertEquals(10, map.height());
        assertEquals(new Position(1, 1), map.playerSpawn());
        assertEquals(new Position(10, 7), map.bossSpawn());
        assertEquals(new Position(12, 1), map.exit());
        assertEquals(List.of(new Position(9, 3), new Position(11, 5), new Position(2, 6),
                new Position(1, 8), new Position(12, 8)), map.enemySpawns());
    }

    @Test
    void createsRightBlockForEachSymbol() throws InvalidMapException {
        GameMap map = loader.parse(MapTestSupport.VALID);
        assertInstanceOf(IndestructibleBlock.class, map.blockAt(new Position(0, 0)).orElseThrow());
        assertInstanceOf(DestructibleBlock.class, map.blockAt(new Position(4, 1)).orElseThrow());
        assertInstanceOf(ReinforcedBlock.class, map.blockAt(new Position(4, 4)).orElseThrow());
        assertTrue(map.blockAt(new Position(2, 1)).isEmpty());
    }

    @Test
    void exitTileHasExitTypeAndSpawnsStayWalkable() throws InvalidMapException {
        GameMap map = loader.parse(MapTestSupport.VALID);
        assertEquals(TileType.EXIT, map.cellAt(map.exit()).getType());
        assertEquals(TileType.FLOOR, map.cellAt(map.playerSpawn()).getType());
        assertTrue(map.isWalkable(map.exit()));
        assertTrue(map.isWalkable(map.playerSpawn()));
        assertTrue(map.isWalkable(map.bossSpawn()));
    }

    @Test
    void bossAreaIsWalkableTilesNearBoss() throws InvalidMapException {
        GameMap map = loader.parse(MapTestSupport.VALID);
        assertTrue(map.bossArea().contains(map.bossSpawn()));
        for (Position p : map.bossArea()) {
            assertTrue(p.distanceTo(map.bossSpawn()) <= MapLoader.BOSS_AREA_RADIUS);
            assertTrue(map.isWalkable(p));
        }
        assertTrue(!map.bossArea().contains(new Position(1, 1)));
    }

    @Test
    void ignoresBlankLines() throws InvalidMapException {
        List<String> rows = new java.util.ArrayList<>(MapTestSupport.VALID);
        rows.add(0, "");
        rows.add("   ");
        assertEquals(10, loader.parse(rows).height());
    }

    @Test
    void missingFileReportsCause() {
        InvalidMapException e = assertThrows(InvalidMapException.class,
                () -> loader.load("config/tidak-ada.txt"));
        assertInstanceOf(IOException.class, e.getCause());
    }

    @Test
    void rejectsUnknownCharacter() {
        InvalidMapException e = assertThrows(InvalidMapException.class,
                () -> loader.parse(MapTestSupport.with(2, 1, '?')));
        assertTrue(e.getMessage().contains("(2,1)"));
    }

    @Test
    void rejectsDuplicateUniqueSpawns() {
        assertThrows(InvalidMapException.class, () -> loader.parse(MapTestSupport.with(2, 1, 'P')));
        assertThrows(InvalidMapException.class, () -> loader.parse(MapTestSupport.with(2, 1, 'B')));
        assertThrows(InvalidMapException.class, () -> loader.parse(MapTestSupport.with(2, 1, 'X')));
    }

    @Test
    void rejectsRaggedRowsAndEmptyFile() {
        List<String> ragged = new java.util.ArrayList<>(MapTestSupport.VALID);
        ragged.set(3, "#.#...#..E##.");
        assertThrows(InvalidMapException.class, () -> loader.parse(ragged));
        assertThrows(InvalidMapException.class, () -> loader.parse(List.of()));
    }
}
