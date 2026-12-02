package nangorblast.ui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import com.googlecode.lanterna.TextColor;
import com.googlecode.lanterna.graphics.TextGraphics;
import com.googlecode.lanterna.screen.Screen;

import nangorblast.core.GameSnapshot;
import nangorblast.core.PlayMode;
import nangorblast.model.GameState;
import nangorblast.model.Position;

final class CliRenderer implements Renderer {
    private final Screen screen;
    private final PlayMode mode;

    CliRenderer(Screen screen, PlayMode mode) {
        this.screen = screen;
        this.mode = mode;
    }

    void menu(boolean help, String notice) throws IOException {
        TextGraphics canvas = begin();
        write(canvas, 2, 1, title(), TextColor.ANSI.GREEN_BRIGHT);
        var lines = new ArrayList<>(help ? List.of(
                "HOW TO PLAY",
                switch (mode) {
                    case COOP -> "Kalahkan Draco dan bawa satu pemain hidup ke X.";
                    case DRACO_PRACTICE -> "Mulai dekat Draco. Latih timing saat dia rentan.";
                    case SOLO -> "Kalahkan lima musuh dan Draco, lalu capai X dalam 300 detik.";
                },
                "W A S D  Bergerak          Spasi  Pasang bom",
                "1 Normal  /  2 Pumped  /  3 Remote       Q  Detonasi",
                "Esc  Jeda/lanjut         R  Ulang         M  Menu",
                "Pumped menghancurkan R. Ambil r untuk membuka Remote.",
                "Hindari !, api, angin, dan ledakan, termasuk bom sendiri.",
                "Draco rentan setelah Fire Breath atau Swoop.") : List.of(
                "[1] Start Game", "[2] How to Play", "[3] Exit"));
        if (help) {
            if (mode == PlayMode.COOP) {
                lines.add("P2   Panah gerak   Enter bom   7/8/9 tipe   0 detonasi");
            }
            lines.add("Esc / M  Kembali");
        }
        for (int i = 0; i < lines.size(); i++) {
            write(canvas, 2, 3 + i, lines.get(i), TextColor.ANSI.WHITE);
        }
        write(canvas, 2, lines.size() + 4, notice, TextColor.ANSI.YELLOW_BRIGHT);
        screen.refresh();
    }

    @Override
    public void render(GameSnapshot frame) throws IOException {
        TextGraphics canvas = begin();
        write(canvas, 2, 0, title(), TextColor.ANSI.GREEN_BRIGHT);
        write(canvas, 2, 1, String.format("Waktu %02d:%02d   Skor %d   Musuh %d",
                frame.seconds() / 60, frame.seconds() % 60, frame.score(), frame.enemiesLeft()),
                TextColor.ANSI.WHITE_BRIGHT);
        for (int y = 0; y < frame.height(); y++) {
            for (int x = 0; x < frame.width(); x++) {
                Position tile = new Position(x, y);
                char symbol = tile.equals(frame.exit()) ? (frame.exitUnlocked() ? 'X' : 'x') :
                        frame.blocks().getOrDefault(tile, '.');
                drawTile(canvas, tile, symbol);
            }
        }
        frame.sprites().forEach(sprite -> drawTile(canvas, sprite.position(), sprite.symbol()));
        int row = 3 + frame.height();
        for (int i = 0; i < frame.players().size(); i++) {
            var player = frame.players().get(i);
            write(canvas, 2, row++, String.format("P%d  Nyawa %d   Bom %s %d/%d   Jarak %d%s",
                    i + 1, player.lives(), player.selectedBomb(), player.activeBombs(), player.bombCapacity(),
                    player.blastRange(), player.invulnerable() ? "  KEBAL" : ""), TextColor.ANSI.CYAN_BRIGHT);
        }
        if (frame.boss() != null) {
            var boss = frame.boss();
            write(canvas, 2, row++, String.format("Draco %d/%d HP  Fase %d%s",
                    boss.health(), boss.maxHealth(), boss.phase(), boss.vulnerable() ? "  RENTAN" : ""),
                    boss.vulnerable() ? TextColor.ANSI.GREEN_BRIGHT : TextColor.ANSI.YELLOW);
        }
        if (frame.state() == GameState.PLAYING) {
            if (mode == PlayMode.DRACO_PRACTICE) {
                write(canvas, 2, row++, DracoPracticeHint.text(frame.boss()), TextColor.ANSI.YELLOW_BRIGHT);
            }
            write(canvas, 2, row++, "WASD  Spasi  1/2/3  Q  Esc", TextColor.ANSI.WHITE);
            if (mode == PlayMode.COOP) {
                write(canvas, 2, row, "P2   Panah  Enter  7/8/9  0", TextColor.ANSI.WHITE);
            }
        } else if (frame.state() == GameState.PAUSED) {
            write(canvas, 2, row, "PAUSE   Esc Lanjut   R Ulang   M Menu", TextColor.ANSI.YELLOW_BRIGHT);
        } else {
            write(canvas, 2, row, frame.state() + "   Skor akhir " + frame.score()
                    + "   R Ulang   M Menu", TextColor.ANSI.YELLOW_BRIGHT);
        }
        screen.refresh();
    }

    private String title() {
        return "NANGOR BLAST  /  " + switch (mode) {
            case SOLO -> "GREEN GARDEN";
            case COOP -> "GREEN GARDEN CO-OP";
            case DRACO_PRACTICE -> "LATIHAN DRACO";
        };
    }

    private TextGraphics begin() {
        screen.doResizeIfNecessary();
        TextGraphics canvas = screen.newTextGraphics();
        // Bersihkan buffer belakang; refresh cukup mengirim tile yang berubah.
        return canvas.fill(' ');
    }

    static void drawTile(TextGraphics canvas, Position tile, char symbol) {
        var color = switch (symbol) {
            case 'P' -> TextColor.ANSI.CYAN_BRIGHT;
            case '2' -> TextColor.ANSI.MAGENTA_BRIGHT;
            case 'B', 'C', 'E' -> TextColor.ANSI.RED_BRIGHT;
            case '!', '^', '*' -> TextColor.ANSI.YELLOW_BRIGHT;
            case '~' -> TextColor.ANSI.CYAN;
            case 'X', 'h', '+', 'f', 's', 'r' -> TextColor.ANSI.GREEN_BRIGHT;
            case 'D', 'R', 'o', 'O', '@' -> TextColor.ANSI.YELLOW;
            case '#' -> TextColor.ANSI.WHITE;
            default -> TextColor.ANSI.BLACK_BRIGHT;
        };
        write(canvas, 2 + tile.x() * 2, 3 + tile.y(), String.valueOf(symbol), color);
    }

    static void write(TextGraphics canvas, int x, int y, String text, TextColor color) {
        var size = canvas.getSize();
        if (y < size.getRows() && x < size.getColumns() && !text.isEmpty()) {
            canvas.setForegroundColor(color).putString(x, y,
                    text.substring(0, Math.min(text.length(), size.getColumns() - x)));
        }
    }
}
