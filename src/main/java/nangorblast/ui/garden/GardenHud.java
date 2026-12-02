package nangorblast.ui.garden;

import java.util.ArrayList;
import java.util.List;

import com.jme3.asset.AssetManager;
import com.jme3.font.BitmapFont;
import com.jme3.font.BitmapText;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector2f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Quad;

import nangorblast.core.GameSnapshot;
import nangorblast.core.PlayMode;
import nangorblast.model.GameState;
import nangorblast.ui.DracoPracticeHint;

final class GardenHud {
    static final int WIDTH = 1120;
    static final int HEIGHT = 720;
    private static final ColorRGBA INK = new ColorRGBA(0.031f, 0.074f, 0.052f, 0.96f);
    private static final ColorRGBA BORDER = new ColorRGBA(0.20f, 0.29f, 0.16f, 1);
    private static final ColorRGBA TEXT = new ColorRGBA(0.94f, 0.97f, 0.87f, 1);
    private static final ColorRGBA MUTED = new ColorRGBA(0.70f, 0.81f, 0.76f, 1);
    private static final ColorRGBA MINT = new ColorRGBA(0.65f, 0.94f, 0.64f, 1);
    private static final ColorRGBA GOLD = new ColorRGBA(1f, 0.74f, 0.39f, 1);

    private final Node layer = new Node("HUD");
    private final AssetManager assets;
    private final BitmapFont font;
    private final PlayMode mode;
    private final List<Button> buttons = new ArrayList<>();
    private float offsetX;
    private float offsetY;
    private float scale = 1;
    private Object previous;

    GardenHud(AssetManager assets, Node parent, PlayMode mode) {
        this.assets = assets;
        this.font = assets.loadFont("Interface/Fonts/Default.fnt");
        this.mode = mode;
        parent.attachChild(layer);
    }

    void resize(int width, int height) {
        scale = Math.max(0.01f, Math.min((float) width / WIDTH, (float) height / HEIGHT));
        offsetX = (width - WIDTH * scale) / 2;
        offsetY = (height - HEIGHT * scale) / 2;
        layer.setLocalScale(scale);
        layer.setLocalTranslation(offsetX, offsetY, 0);
    }

    void menu(boolean help, String notice) {
        if (!redraw(List.of(help, notice))) {
            return;
        }
        panel(30, 134, 390, help ? 482 : 412);
        text(areaTitle(), 57, help ? 586 : 515, 18, MINT, 3);
        text(help ? "How to Play" : "Nangor Blast", 55, help ? 548 : 476, 46, TEXT, 3);
        if (help) {
            text(switch (mode) {
                case COOP -> "Kalahkan Draco bersama-sama.";
                case DRACO_PRACTICE -> "Mulai di dekat Draco.";
                case SOLO -> "Kalahkan lima musuh dan Draco.";
            }, 57, 476, 19, TEXT, 3);
            text(switch (mode) {
                case COOP -> "Satu pemain hidup mencapai pintu keluar.";
                case DRACO_PRACTICE -> "Latih timing bom pada jendela rentan.";
                case SOLO -> "Capai pintu keluar dalam 300 detik.";
            }, 57, 446, 18, TEXT, 3);
            text("WASD   Gerak      Spasi   Pasang bom", 57, 396, 18, MUTED, 3);
            text("1 / 2 / 3   Pilih bom      Q   Detonasi", 57, 366, 18, MUTED, 3);
            text("Esc   Jeda      R   Ulang      M   Menu", 57, 336, 18, MUTED, 3);
            if (mode == PlayMode.COOP) {
                text("P2   Panah gerak      Enter pasang bom", 57, 286, 18, MINT, 3);
                text("7 / 8 / 9   Pilih bom      0   Detonasi", 57, 256, 18, MINT, 3);
            } else {
                text("Pumped menghancurkan batu R.", 57, 286, 18, GOLD, 3);
                text("Draco rentan setelah Fire Breath / Swoop.", 57, 256, 16, GOLD, 3);
            }
            button(57, 161, 336, 48, "[Esc] Kembali", "back", false);
        } else {
            text("Kalahkan Draco. Temukan jalan keluar.", 57, 414, 17, MUTED, 3);
            button(57, 325, 336, 51, "[1] Start Game", "start", true);
            button(57, 261, 336, 51, "[2] How to Play", "help", false);
            button(57, 197, 336, 51, "[3] Exit", "exit", false);
            // Pesan path dapat panjang. Batasi lebar agar tombol tetap terbaca.
            String message = notice.length() > 46 ? notice.substring(0, 43) + "..." : notice;
            text(message, 57, 175, 15, GOLD, 3);
        }
    }

    void play(GameSnapshot frame) {
        var status = List.of(frame.state(), frame.seconds(), frame.score(), frame.players(), frame.enemiesLeft(),
                java.util.Optional.ofNullable(frame.boss()), frame.exitUnlocked());
        if (!redraw(status)) {
            return;
        }
        panel(22, 641, 307, 60);
        stat("WAKTU", String.format("%02d:%02d", frame.seconds() / 60, frame.seconds() % 60), 38);
        stat("SKOR", Integer.toString(frame.score()), 145);
        stat("MUSUH", Integer.toString(frame.enemiesLeft()), 246);
        panel(797, 641, 301, 60);
        if (frame.boss() == null) {
            text(frame.exitUnlocked() ? "Pintu keluar terbuka" : "Kalahkan musuh tersisa", 813, 682, 20, MINT, 3);
        } else {
            var boss = frame.boss();
            text("DRACO   FASE " + boss.phase(), 813, 687, 14, boss.vulnerable() ? GOLD : TEXT, 3);
            rect(813, 653, 208, 10, BORDER, 2);
            rect(813, 653, 208f * boss.health() / boss.maxHealth(), 10, boss.vulnerable() ? GOLD : MINT, 3);
            text(boss.health() + "/" + boss.maxHealth(), 1034, 668, 17, TEXT, 3);
        }
        for (int i = 0; i < frame.players().size(); i++) {
            var player = frame.players().get(i);
            float x = 22 + i * 326;
            panel(x, 20, 312, 58);
            text("P" + (i + 1) + "   NYAWA " + player.lives()
                    + (player.invulnerable() ? "   KEBAL" : ""), x + 16, 66, 15, MINT, 3);
            text(player.selectedBomb() + " " + player.activeBombs() + "/" + player.bombCapacity()
                    + "   Jarak " + player.blastRange() + (player.remoteUnlocked() ? "   Remote aktif" : ""),
                    x + 16, 46, 17, TEXT, 3);
        }
        panel(907, 20, 191, 58);
        text("Esc Jeda / Lanjut", 923, 66, 16, MUTED, 3);
        text("R Ulang   M Menu", 923, 46, 16, MUTED, 3);
        if (mode == PlayMode.DRACO_PRACTICE) {
            panel(350, 20, 414, 58);
            text(DracoPracticeHint.text(frame.boss()), 366, 58, 18, GOLD, 3);
        }
        if (frame.state() != GameState.PLAYING) {
            panel(355, 230, 410, 263);
            String title = switch (frame.state()) {
                case PAUSED -> "Dijeda";
                case WIN -> "Green Garden aman";
                case LOSE -> "Misi berakhir";
                default -> "";
            };
            text(title, 385, 464, 31, TEXT, 3);
            String summary = frame.state() == GameState.PAUSED ? "Perjalanan Deeper menunggu."
                    : frame.state() + "   |   Skor akhir " + frame.score();
            text(summary, 385, 412, 20, GOLD, 3);
            if (frame.state() == GameState.PAUSED) {
                button(385, 330, 350, 46, "[Esc] Lanjut", "pause", true);
            }
            button(385, 256, 163, 46, "[R] Ulang", "restart", frame.state() != GameState.PAUSED);
            button(568, 256, 167, 46, "[M] Menu", "back", false);
        }
    }

    private String areaTitle() {
        return switch (mode) {
            case SOLO -> "Green Garden";
            case COOP -> "Green Garden Co-op";
            case DRACO_PRACTICE -> "Latihan Draco";
        };
    }

    String click(Vector2f cursor) {
        float x = (cursor.x - offsetX) / scale;
        float y = (cursor.y - offsetY) / scale;
        return buttons.stream().filter(button -> button.contains(x, y)).findFirst()
                .map(Button::action).orElse("");
    }

    private boolean redraw(Object state) {
        if (state.equals(previous)) {
            return false;
        }
        previous = state;
        layer.detachAllChildren();
        buttons.clear();
        return true;
    }

    private void stat(String label, String value, float x) {
        text(label, x, 687, 13, MUTED, 3);
        text(value, x, 670, 23, TEXT, 3);
    }

    private void panel(float x, float y, float width, float height) {
        rect(x - 1, y - 1, width + 2, height + 2, BORDER, 0);
        rect(x, y, width, height, INK, 1);
    }

    private void button(float x, float y, float width, float height, String caption, String action, boolean primary) {
        rect(x, y, width, height, primary ? MINT : BORDER, 2);
        text(caption, x + 16, y + height - 14, 19, primary ? INK : TEXT, 3);
        buttons.add(new Button(x, y, width, height, action));
    }

    private void text(String label, float x, float y, float size, ColorRGBA color, float depth) {
        var text = new BitmapText(font);
        text.setText(label);
        text.setSize(size);
        text.setColor(color);
        text.setLocalTranslation(x, y, depth);
        layer.attachChild(text);
    }

    private void rect(float x, float y, float width, float height, ColorRGBA color, float depth) {
        var geometry = new Geometry("HUD surface", new Quad(width, height));
        var material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        material.setColor("Color", color);
        material.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
        geometry.setMaterial(material);
        geometry.setLocalTranslation(x, y, depth);
        layer.attachChild(geometry);
    }

    private record Button(float x, float y, float width, float height, String action) {
        boolean contains(float px, float py) {
            return px >= x && px <= x + width && py >= y && py <= y + height;
        }
    }
}
