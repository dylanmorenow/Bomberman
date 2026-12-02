package nangorblast.map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class MapValidatorTest {
    private final MapLoader loader = new MapLoader(new EntityFactory());
    private final MapValidator validator = new MapValidator();

    @Test
    void greenGardenIsValid() throws InvalidMapException {
        assertDoesNotThrow(() -> validator.validate(loader.load(MapTestSupport.GREEN_GARDEN)));
    }

    @Test
    void rejectsWrongSize() throws InvalidMapException {
        GameMap small = loader.parse(List.of("#####", "#P.X#", "#..B#", "#####"));
        InvalidMapException e = assertThrows(InvalidMapException.class, () -> validator.validate(small));
        assertTrue(e.getMessage().contains("14x10"));
    }

    @Test
    void rejectsMissingPlayerBossOrExit() throws InvalidMapException {
        assertThrows(InvalidMapException.class,
                () -> validator.validate(loader.parse(MapTestSupport.with(1, 1, '.'))));
        assertThrows(InvalidMapException.class,
                () -> validator.validate(loader.parse(MapTestSupport.with(10, 7, '.'))));
        assertThrows(InvalidMapException.class,
                () -> validator.validate(loader.parse(MapTestSupport.with(12, 1, '.'))));
    }

    @Test
    void rejectsExitWalledOffByIndestructibleBlocks() throws InvalidMapException {
        GameMap map = loader.parse(wallAroundExit('#', '#'));
        InvalidMapException e = assertThrows(InvalidMapException.class, () -> validator.validate(map));
        assertTrue(e.getMessage().contains("Tidak terjangkau"));
    }

    @Test
    void destructibleOrReinforcedBlocksDoNotCountAsWalls() throws InvalidMapException {
        GameMap map = loader.parse(wallAroundExit('D', 'R'));
        assertDoesNotThrow(() -> validator.validate(map));
    }

    /** Exit di (12,1): tutup tetangga terbukanya (11,1) dan (12,2) dengan block yang diberikan. */
    private static List<String> wallAroundExit(char left, char below) {
        List<String> rows = new java.util.ArrayList<>(MapTestSupport.VALID);
        rows.set(1, replaceAt(rows.get(1), 11, left));
        rows.set(2, replaceAt(rows.get(2), 12, below));
        return rows;
    }

    private static String replaceAt(String row, int x, char c) {
        StringBuilder sb = new StringBuilder(row);
        sb.setCharAt(x, c);
        return sb.toString();
    }
}
