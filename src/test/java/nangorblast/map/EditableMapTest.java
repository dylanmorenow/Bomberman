package nangorblast.map;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import nangorblast.core.GreenGardenSessionFactory;
import nangorblast.model.Position;
import nangorblast.powerup.PowerUpType;

class EditableMapTest {
    @TempDir
    Path directory;

    @Test
    void editsPersistAndSavedPowerUpsArePlayable() throws Exception {
        Path file = directory.resolve("kebun.txt");
        var layout = EditableMap.open(file);
        Position remote = new Position(2, 1);
        assertTrue(layout.paint(remote, 'r'));
        Position spawn = new Position(1, 2);
        assertTrue(layout.paint(spawn, 'P'));
        assertEquals('.', layout.symbolAt(new Position(1, 1)));
        layout.save(file);

        assertEquals('r', EditableMap.open(file).symbolAt(remote));
        var world = new GreenGardenSessionFactory(file.toString()).create().world();
        assertEquals(spawn, world.players().getFirst().getPosition());
        assertEquals(1, world.powerUps().size());
        assertEquals(remote, world.powerUps().getFirst().getPosition());
        assertEquals(PowerUpType.REMOTE_DETONATOR, world.powerUps().getFirst().getType());
    }

    @Test
    void invalidEditDoesNotOverwriteTheLastValidFile() throws Exception {
        Path file = directory.resolve("kebun.txt");
        var layout = EditableMap.open(file);
        layout.save(file);
        String before = Files.readString(file);
        layout.paint(new Position(2, 6), '.');
        var error = assertThrows(InvalidMapException.class, () -> layout.save(file));
        assertTrue(error.getMessage().contains("5 spawn"));
        assertEquals(before, Files.readString(file));
    }

    @Test
    void powerUpBehindPermanentWallsIsRejected() throws Exception {
        var layout = EditableMap.open(directory.resolve("belum-ada.txt"));
        layout.paint(new Position(0, 0), 'r');
        var error = assertThrows(InvalidMapException.class, layout::validate);
        assertTrue(error.getMessage().contains("Tidak terjangkau"));
    }
}
