package nangorblast.ui.garden;

import java.util.ArrayList;
import java.util.List;

import com.jme3.asset.AssetManager;
import com.jme3.font.BitmapFont;
import com.jme3.font.BitmapText;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Vector2f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import com.jme3.scene.VertexBuffer;

import nangorblast.bomb.BombType;
import nangorblast.core.GameSnapshot;
import nangorblast.core.PlayMode;
import nangorblast.input.InputKey;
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
    private static final ColorRGBA PAPER = new ColorRGBA(0.94f, 0.91f, 0.80f, 1);
    private static final ColorRGBA QUIET = new ColorRGBA(0.59f, 0.64f, 0.55f, 1);
    private static final ColorRGBA HEART = new ColorRGBA(0.76f, 0.15f, 0.19f, 1);
    static final ColorRGBA P1 = new ColorRGBA(1f, 0.65f, 0.23f, 1);
    static final ColorRGBA P2 = new ColorRGBA(0.29f, 0.77f, 0.94f, 1);
    private static final List<InputKey> P1_SELECTION = List.of(InputKey.ONE, InputKey.TWO, InputKey.THREE);
    private static final List<InputKey> P2_SELECTION = List.of(InputKey.SEVEN, InputKey.EIGHT, InputKey.NINE);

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

    void menu(boolean help, String notice, GardenMusic.State music) {
        if (!redraw(List.of(help, notice, music))) {
            return;
        }
        musicButton(music, 900, 646);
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

    void play(GameSnapshot frame, GardenMusic.State music) {
        var status = List.of(frame.state(), frame.seconds(), frame.score(), frame.players(), frame.enemiesLeft(),
                java.util.Optional.ofNullable(frame.boss()), frame.exitUnlocked(), music);
        if (!redraw(status)) {
            return;
        }
        boolean coop = frame.players().size() == 2;
        float timerX = coop ? 367 : 459;
        float scoreX = coop ? 555 : 895;
        card(timerX, 645, 174, 58, PAPER);
        float clockX = timerX + 28;
        rounded(clockX - 11, 663, 22, 22, 11, INK, 2);
        rounded(clockX - 8, 666, 16, 16, 8, PAPER, 3);
        rounded(clockX - 1, 674, 2, 6, 1, INK, 4);
        rounded(clockX, 673, 5, 2, 1, INK, 4);
        centered(String.format("%02d:%02d", frame.seconds() / 60, frame.seconds() % 60),
                timerX + 105, 691, 36, frame.seconds() <= 30 ? HEART : INK, 3);
        card(scoreX, 645, coop ? 187 : 209, 58, PAPER);
        text("SKOR", scoreX + 16, 681, 14, INK, 3);
        centered(String.format("%06d", frame.score()), scoreX + (coop ? 120 : 132), 689, 31, INK, 3);

        for (int i = 0; i < frame.players().size(); i++) {
            var player = frame.players().get(i);
            playerStatus(player, i, i == 0 ? 16 : 774);
            bombOptions(player, i, i == 0 ? 16 : 752, frame.state() == GameState.PLAYING);
        }
        objectives(frame, coop ? 376 : 421, coop ? 360 : 683);
        if (mode == PlayMode.DRACO_PRACTICE) {
            card(367, 69, 386, 36, PAPER);
            centered(DracoPracticeHint.text(frame.boss()), 560, 97, 16, INK, 3);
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
                musicButton(music, 549, 429);
                button(385, 330, 350, 46, "[Esc] Lanjut", "pause", true);
            }
            button(385, 256, 163, 46, "[R] Ulang", "restart", frame.state() != GameState.PAUSED);
            button(568, 256, 167, 46, "[M] Menu", "back", false);
        }
    }

    private void musicButton(GardenMusic.State state, float x, float y) {
        switch (state) {
            case ON -> button(x, y, 186, 40, "[F2] Musik aktif", "music", false);
            case OFF -> button(x, y, 186, 40, "[F2] Musik mati", "music", false);
            case UNAVAILABLE -> text("Audio tidak tersedia", x + 9, y + 26, 16, MUTED, 3);
        }
    }

    private void playerStatus(GameSnapshot.PlayerStatus player, int index, float x) {
        ColorRGBA accent = index == 0 ? P1 : P2;
        card(x, 645, 330, 58, PAPER);
        rounded(x + 10, 656, 44, 36, 12, accent, 2);
        centered("P" + (index + 1), x + 32, 687, 21, INK, 3);
        for (int i = 0; i < 5; i++) {
            heart(x + 72 + i * 20, 675, i < player.lives() ? HEART : QUIET);
        }
        text("BOM " + player.activeBombs() + "/" + player.bombCapacity(), x + 172, 687, 16, INK, 3);
        text("DAYA " + player.blastRange() + "/5"
                + (player.invulnerable() ? "  KEBAL" : ""), x + 172, 669, 15, INK, 3);
    }

    private void bombOptions(GameSnapshot.PlayerStatus player, int index, float x, boolean playing) {
        ColorRGBA accent = index == 0 ? P1 : P2;
        List<InputKey> keys = index == 0 ? P1_SELECTION : P2_SELECTION;
        BombType[] types = BombType.values();
        for (int i = 0; i < types.length; i++) {
            BombType type = types[i];
            boolean unlocked = player.lives() > 0 && (type != BombType.REMOTE || player.remoteUnlocked());
            ColorRGBA fill = unlocked ? (type == player.selectedBomb() ? accent : PAPER) : QUIET;
            float left = x + i * 120;
            card(left, 17, 113, 45, fill);
            rounded(left + 8, 28, 23, 23, 11, INK, 2);
            centered(Integer.toString(i + (index == 0 ? 1 : 7)), left + 19.5f, 48, 15, TEXT, 3);
            if (unlocked || type != BombType.REMOTE) {
                rounded(left + 38, 35, 10, 10, 5, unlocked ? bombColor(type) : BORDER, 2);
            } else {
                rounded(left + 39, 37, 8, 10, 4, INK, 2);
                rounded(left + 41, 38, 4, 7, 2, QUIET, 3);
                rounded(left + 37, 34, 12, 8, 2, INK, 4);
            }
            text(switch (type) {
                case NORMAL -> "Normal";
                case PUMPED -> "Pumped";
                case REMOTE -> "Remote";
            }, left + 54, 49, 15, INK, 3);
            if (playing && unlocked) {
                buttons.add(new Button(left, 17, 113, 45, keys.get(i).name()));
            }
        }
    }

    private void objectives(GameSnapshot frame, float x, float width) {
        float slot = width / 3;
        card(x, 17, width, 45, PAPER);
        int normalEnemies = frame.enemiesLeft() - (frame.boss() == null ? 0 : 1);
        centered(normalEnemies + " musuh", x + slot / 2, 50, 17, INK, 3);
        if (frame.boss() == null) {
            centered("Draco kalah", x + slot * 1.5f, 50, 16, INK, 3);
        } else {
            var boss = frame.boss();
            centered("Draco " + boss.health() + "/" + boss.maxHealth(),
                    x + slot * 1.5f, 53, 16, boss.vulnerable() ? HEART : INK, 3);
            rounded(x + slot + 10, 28, slot - 20, 4, 2, QUIET, 2);
            rounded(x + slot + 10, 28, (slot - 20) * boss.health() / boss.maxHealth(),
                    4, 2, boss.vulnerable() ? HEART : BORDER, 3);
        }
        centered(frame.exitUnlocked() ? "Exit buka" : "Exit terkunci", x + slot * 2.5f, 50, 16, INK, 3);
    }

    static ColorRGBA bombColor(BombType type) {
        return switch (type) {
            case NORMAL -> new ColorRGBA(0.09f, 0.13f, 0.18f, 1);
            case PUMPED -> new ColorRGBA(0.77f, 0.17f, 0.08f, 1);
            case REMOTE -> new ColorRGBA(0.07f, 0.39f, 0.62f, 1);
        };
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

    private void card(float x, float y, float width, float height, ColorRGBA fill) {
        rounded(x, y - 4, width, height + 4, 18, INK, 0);
        rounded(x + 3, y + 3, width - 6, height - 6, 15, fill, 1);
    }

    private void panel(float x, float y, float width, float height) {
        rounded(x - 1, y - 1, width + 2, height + 2, 15, BORDER, 0);
        rounded(x, y, width, height, 14, INK, 1);
    }

    private void button(float x, float y, float width, float height, String caption, String action, boolean primary) {
        rounded(x, y, width, height, 13, primary ? MINT : BORDER, 2);
        text(caption, x + 16, y + height - 14, 19, primary ? INK : TEXT, 3);
        buttons.add(new Button(x, y, width, height, action));
    }

    private void text(String label, float x, float y, float size, ColorRGBA color, float depth) {
        var labelText = label(label, size, color);
        labelText.setLocalTranslation(x, y, depth);
        layer.attachChild(labelText);
    }

    private void centered(String text, float cx, float y, float size, ColorRGBA color, float depth) {
        var labelText = label(text, size, color);
        labelText.setLocalTranslation(cx - labelText.getLineWidth() / 2, y, depth);
        layer.attachChild(labelText);
    }

    private BitmapText label(String text, float size, ColorRGBA color) {
        var labelText = new BitmapText(font);
        labelText.setText(text);
        labelText.setSize(size);
        labelText.setColor(color);
        return labelText;
    }

    private void heart(float x, float y, ColorRGBA color) {
        float[] vertices = new float[25 * 3];
        for (int i = 0; i < 24; i++) {
            float a = i * FastMath.TWO_PI / 24;
            float sin = FastMath.sin(a);
            vertices[(i + 1) * 3] = 8 * sin * sin * sin;
            vertices[(i + 1) * 3 + 1] = 0.53f * (13 * FastMath.cos(a) - 5 * FastMath.cos(2 * a)
                    - 2 * FastMath.cos(3 * a) - FastMath.cos(4 * a));
        }
        fill(vertices, x, y, color, 3);
    }

    private void rounded(float x, float y, float width, float height, float radius, ColorRGBA color, float depth) {
        if (width <= 0 || height <= 0) {
            return;
        }
        float r = Math.min(radius, Math.min(width, height) / 2);
        float[] vertices = new float[25 * 3];
        vertices[0] = width / 2;
        vertices[1] = height / 2;
        float[] cx = {width - r, r, r, width - r};
        float[] cy = {height - r, height - r, r, r};
        for (int corner = 0; corner < 4; corner++) {
            for (int step = 0; step < 6; step++) {
                float angle = FastMath.HALF_PI * (corner + step / 5f);
                int vertex = 1 + corner * 6 + step;
                vertices[vertex * 3] = cx[corner] + FastMath.cos(angle) * r;
                vertices[vertex * 3 + 1] = cy[corner] + FastMath.sin(angle) * r;
            }
        }
        fill(vertices, x, y, color, depth);
    }

    private void fill(float[] vertices, float x, float y, ColorRGBA color, float depth) {
        int edges = vertices.length / 3 - 1;
        short[] indices = new short[edges * 3];
        for (int i = 0; i < edges; i++) {
            indices[i * 3 + 1] = (short) (i + 1);
            indices[i * 3 + 2] = (short) ((i + 1) % edges + 1);
        }
        var mesh = new Mesh();
        mesh.setBuffer(VertexBuffer.Type.Position, 3, vertices);
        mesh.setBuffer(VertexBuffer.Type.Index, 3, indices);
        mesh.updateBound();
        var geometry = new Geometry("HUD surface", mesh);
        var material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        material.setColor("Color", color);
        material.getAdditionalRenderState().setFaceCullMode(RenderState.FaceCullMode.Off);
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
