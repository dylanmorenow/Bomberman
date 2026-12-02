package nangorblast.map;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

import nangorblast.model.Position;

/** Dokumen map di editor. Perubahan baru ditulis setelah seluruh layout lolos validasi. */
public final class EditableMap {
    private static final String SYMBOLS = ".#DRPEBX+fsrh";
    private final char[][] rows;

    private EditableMap(List<String> source) throws InvalidMapException {
        var layout = source.stream().map(String::stripTrailing).filter(row -> !row.isEmpty()).toList();
        if (layout.size() != GameMap.HEIGHT || layout.stream().anyMatch(row -> row.length() != GameMap.WIDTH)) {
            throw new InvalidMapException("Editor memerlukan map 14x10");
        }
        rows = layout.stream().map(String::toCharArray).toArray(char[][]::new);
        for (String row : layout) {
            for (char tile : row.toCharArray()) {
                if (SYMBOLS.indexOf(tile) < 0) {
                    throw new InvalidMapException("Simbol map tidak dikenal: " + tile);
                }
            }
        }
    }

    public static EditableMap open(Path path) throws IOException, InvalidMapException {
        return new EditableMap(Files.notExists(path) ? MapLoader.defaultRows() : Files.readAllLines(path));
    }

    public char symbolAt(Position p) {
        return rows[p.y()][p.x()];
    }

    public boolean paint(Position p, char symbol) {
        if (SYMBOLS.indexOf(symbol) < 0) {
            throw new IllegalArgumentException("Simbol tidak dikenal: " + symbol);
        }
        if (symbolAt(p) == symbol) {
            return false;
        }
        if ("PBX".indexOf(symbol) >= 0) {
            // P, B, dan X memindahkan titik yang lama ke tile baru.
            for (char[] row : rows) {
                for (int x = 0; x < row.length; x++) {
                    if (row[x] == symbol) {
                        row[x] = '.';
                    }
                }
            }
        }
        rows[p.y()][p.x()] = symbol;
        return true;
    }

    private List<String> lines() {
        var result = new ArrayList<String>(rows.length);
        for (char[] row : rows) {
            result.add(new String(row));
        }
        return result;
    }

    public void validate() throws InvalidMapException {
        new MapValidator().validate(new MapLoader(new EntityFactory()).parse(lines()));
    }

    public void save(Path path) throws IOException, InvalidMapException {
        validate();
        Path target = path.toAbsolutePath();
        Path temp = Files.createTempFile(target.getParent(), ".nangorblast-", ".tmp");
        try {
            Files.write(temp, lines());
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
