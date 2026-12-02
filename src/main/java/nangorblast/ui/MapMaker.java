package nangorblast.ui;

import java.io.IOException;
import java.nio.file.Path;

import com.googlecode.lanterna.TextColor;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.screen.Screen;
import com.googlecode.lanterna.terminal.DefaultTerminalFactory;

import nangorblast.map.EditableMap;
import nangorblast.map.GameMap;
import nangorblast.map.InvalidMapException;
import nangorblast.model.Direction;
import nangorblast.model.Position;

public final class MapMaker {
    private final Path file;
    private final EditableMap layout;
    private Position cursor = new Position(1, 1);
    private String status = "Enter untuk menyimpan map yang valid.";
    private boolean changed;
    private boolean confirmExit;

    private MapMaker(Path file) throws IOException, InvalidMapException {
        this.file = file;
        this.layout = EditableMap.open(file);
    }

    public static void run(Path file) throws IOException, InvalidMapException {
        var editor = new MapMaker(file);
        try (var screen = new DefaultTerminalFactory().setForceTextTerminal(true).createScreen()) {
            screen.startScreen();
            screen.setCursorPosition(null);
            editor.edit(screen);
        }
    }

    private void edit(Screen screen) throws IOException {
        while (true) {
            render(screen);
            KeyStroke key = screen.readInput();
            if (key == null || key.getKeyType() == KeyType.EOF) {
                return;
            }
            if (key.getKeyType() == KeyType.Escape) {
                if (!changed || confirmExit) {
                    return;
                }
                confirmExit = true;
                status = "Perubahan belum disimpan. Tekan Esc lagi untuk keluar.";
                continue;
            }
            confirmExit = false;
            switch (key.getKeyType()) {
                case ArrowUp -> move(Direction.UP);
                case ArrowDown -> move(Direction.DOWN);
                case ArrowLeft -> move(Direction.LEFT);
                case ArrowRight -> move(Direction.RIGHT);
                case Enter -> validate(true);
                case Character -> {
                    if (key.getCharacter() != null && !key.isCtrlDown() && !key.isAltDown()) {
                        character(Character.toLowerCase(key.getCharacter()));
                    }
                }
                default -> { }
            }
        }
    }

    private void character(char key) {
        switch (key) {
            case 'w' -> move(Direction.UP);
            case 'a' -> move(Direction.LEFT);
            case 's' -> move(Direction.DOWN);
            case 'd' -> move(Direction.RIGHT);
            case 'v' -> validate(false);
            default -> {
                char symbol = switch (key) {
                    case '1' -> '.';
                    case '2' -> '#';
                    case '3' -> 'D';
                    case '4' -> 'R';
                    case '5' -> '+';
                    case '6' -> 'f';
                    case '7' -> 's';
                    case '8' -> 'r';
                    case '9' -> 'h';
                    case 'p', 'e', 'b', 'x' -> Character.toUpperCase(key);
                    default -> 0;
                };
                if (symbol != 0 && layout.paint(cursor, symbol)) {
                    changed = true;
                    status = "Tile diubah. V untuk memeriksa, Enter untuk menyimpan.";
                }
            }
        }
    }

    private void move(Direction direction) {
        Position next = cursor.move(direction);
        if (next.x() >= 0 && next.x() < GameMap.WIDTH && next.y() >= 0 && next.y() < GameMap.HEIGHT) {
            cursor = next;
        }
    }

    private void validate(boolean save) {
        try {
            if (save) {
                layout.save(file);
                changed = false;
                status = "Map disimpan. Mainkan dengan --map " + file;
            } else {
                layout.validate();
                status = "Map valid.";
            }
        } catch (IOException | InvalidMapException failure) {
            status = failure.getMessage();
        }
    }

    private void render(Screen screen) throws IOException {
        screen.doResizeIfNecessary();
        screen.clear();
        var canvas = screen.newTextGraphics();
        CliRenderer.write(canvas, 2, 0, "MAP MAKER  /  GREEN GARDEN", TextColor.ANSI.GREEN_BRIGHT);
        CliRenderer.write(canvas, 2, 1, file.toString() + (changed ? "  *" : ""), TextColor.ANSI.WHITE);
        for (int y = 0; y < GameMap.HEIGHT; y++) {
            for (int x = 0; x < GameMap.WIDTH; x++) {
                Position tile = new Position(x, y);
                CliRenderer.drawTile(canvas, tile, layout.symbolAt(tile));
            }
        }
        int x = 2 + cursor.x() * 2;
        int y = 3 + cursor.y();
        var size = canvas.getSize();
        if (x < size.getColumns() && y < size.getRows()) {
            canvas.setBackgroundColor(TextColor.ANSI.GREEN_BRIGHT)
                    .setForegroundColor(TextColor.ANSI.BLACK).setCharacter(x, y, layout.symbolAt(cursor));
            canvas.setBackgroundColor(TextColor.ANSI.DEFAULT);
        }
        int row = GameMap.HEIGHT + 4;
        CliRenderer.write(canvas, 2, row, "Panah/WASD   Gerak   V Validasi   Enter Simpan   Esc Keluar", TextColor.ANSI.WHITE);
        CliRenderer.write(canvas, 2, row + 1, "1 Lantai  2 Batu  3 Peti  4 Reinforced   P/E/B/X Spawn", TextColor.ANSI.WHITE);
        CliRenderer.write(canvas, 2, row + 2, "5 Bomb Up  6 Fire Up  7 Speed Up  8 Remote  9 Heart", TextColor.ANSI.WHITE);
        CliRenderer.write(canvas, 2, row + 4, status, TextColor.ANSI.YELLOW_BRIGHT);
        screen.refresh();
    }
}
