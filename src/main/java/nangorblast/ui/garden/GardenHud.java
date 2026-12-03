package nangorblast.ui.garden;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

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
import com.jme3.scene.Spatial;
import com.jme3.scene.VertexBuffer;
import com.jme3.ui.Picture;

import nangorblast.bomb.BombType;
import nangorblast.core.GameSnapshot;
import nangorblast.core.PlayMode;
import nangorblast.input.InputKey;
import nangorblast.model.GameState;
import nangorblast.ui.DracoPracticeHint;

final class GardenHud {
    static final int WIDTH = 1120;
    static final int HEIGHT = 720;
    static final String UI = "assets/green-garden/ui/";
    static final ColorRGBA INK = new ColorRGBA(0.018f, 0.052f, 0.044f, 1);
    private static final ColorRGBA BORDER = new ColorRGBA(0.27f, 0.25f, 0.12f, 1);
    private static final ColorRGBA TEXT = new ColorRGBA(0.97f, 0.91f, 0.73f, 1);
    private static final ColorRGBA MUTED = new ColorRGBA(0.69f, 0.75f, 0.63f, 1);
    private static final ColorRGBA MINT = new ColorRGBA(0.55f, 0.80f, 0.64f, 1);
    private static final ColorRGBA GOLD = new ColorRGBA(0.96f, 0.68f, 0.27f, 1);
    private static final ColorRGBA JADE = new ColorRGBA(0.045f, 0.13f, 0.105f, 1);
    private static final ColorRGBA QUIET = new ColorRGBA(0.10f, 0.19f, 0.15f, 1);
    private static final ColorRGBA HEART = new ColorRGBA(0.96f, 0.36f, 0.26f, 1);
    static final ColorRGBA P1 = new ColorRGBA(1f, 0.65f, 0.23f, 1);
    static final ColorRGBA P2 = new ColorRGBA(0.29f, 0.77f, 0.94f, 1);
    private static final List<InputKey> P1_SELECTION = List.of(InputKey.ONE, InputKey.TWO, InputKey.THREE);
    private static final List<InputKey> P2_SELECTION = List.of(InputKey.SEVEN, InputKey.EIGHT, InputKey.NINE);

    private final Node layer = new Node("HUD");
    private final Picture backdrop = new Picture("Ilustrasi lobi");
    private final Picture wordmark = new Picture("Nangor Blast");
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
        this.font = assets.loadFont(UI + "canopy.fnt");
        this.mode = mode;
        backdrop.setImage(assets, UI + "lobby.jpg", false);
        backdrop.setLocalTranslation(0, 0, -4);
        wordmark.setImage(assets, UI + "wordmark.png", true);
        wordmark.setWidth(384);
        wordmark.setHeight(188);
        wordmark.setLocalTranslation(28, 421, 2);
        parent.attachChild(backdrop);
        parent.attachChild(layer);
    }

    void resize(int width, int height) {
        scale = Math.max(0.01f, Math.min((float) width / WIDTH, (float) height / HEIGHT));
        offsetX = (width - WIDTH * scale) / 2;
        offsetY = (height - HEIGHT * scale) / 2;
        layer.setLocalScale(scale);
        layer.setLocalTranslation(offsetX, offsetY, 0);
        float coverWidth = Math.max(width, height * (1672f / 941));
        float coverHeight = coverWidth * (941f / 1672);
        backdrop.setWidth(coverWidth);
        backdrop.setHeight(coverHeight);
        backdrop.setLocalTranslation((width - coverWidth) / 2, (height - coverHeight) / 2, -4);
    }

    void menu(boolean help, String notice, GardenMusic.State music) {
        if (!redraw(List.of(help, notice, music))) {
            return;
        }
        backdrop.setCullHint(Spatial.CullHint.Inherit);
        musicButton(music, 900, 646);
        if (help) {
            panel(30, 127, 410, 485);
            helpLine("Panduan " + areaTitle(), 561, 18, MINT);
            centered("Cara main", 55, 499, 360, 52, 43, TEXT, 3);
            helpLine(switch (mode) {
                case COOP -> "Kalahkan Draco bersama-sama.";
                case DRACO_PRACTICE -> "Mulai di dekat Draco.";
                case SOLO -> "Kalahkan lima musuh dan Draco.";
            }, 452, 19, TEXT);
            helpLine(switch (mode) {
                case COOP -> "Satu pemain hidup mencapai pintu keluar.";
                case DRACO_PRACTICE -> "Latih timing bom pada jendela rentan.";
                case SOLO -> "Capai pintu keluar dalam 300 detik.";
            }, 422, 18, TEXT);
            helpLine("WASD   Gerak      Spasi   Pasang bom", 375, 18, MUTED);
            helpLine("1 / 2 / 3   Pilih bom      Q   Detonasi", 345, 18, MUTED);
            helpLine("Esc   Jeda      R   Ulang      M   Menu", 315, 18, MUTED);
            if (mode == PlayMode.COOP) {
                helpLine("P2   Panah gerak      Enter pasang bom", 265, 18, MINT);
                helpLine("7 / 8 / 9   Pilih bom      0   Detonasi", 235, 18, MINT);
            } else {
                helpLine("Pumped menghancurkan batu R.", 265, 18, GOLD);
                helpLine("Ledakkan bom saat Draco bertanda RENTAN.", 235, 17, GOLD);
            }
            button(67, 161, 336, 48, "[Esc] Kembali", "back", false);
        } else {
            layer.attachChild(wordmark);
            centered(areaTitle(), 45, 365, 350, 36, 24, TEXT, 3);
            button(45, 298, 350, 54, "[1] Mulai", "start", true);
            button(45, 235, 350, 49, "[2] Cara main", "help", false);
            button(45, 174, 350, 47, "[3] Keluar", "exit", false);
            if (!notice.isEmpty()) {
                String message = notice.length() > 46 ? notice.substring(0, 43) + "..." : notice;
                centered(message, 45, 127, 350, 35, 17, GOLD, 3);
            }
        }
    }

    private void helpLine(String text, float y, float size, ColorRGBA color) {
        centered(text, 48, y, 374, 27, size, color, 3);
    }

    void play(GameSnapshot frame, GardenMusic.State music) {
        var status = List.of(frame.state(), frame.seconds(), frame.score(), frame.players(), frame.enemiesLeft(),
                java.util.Optional.ofNullable(frame.boss()), frame.exitUnlocked(), music);
        if (!redraw(status)) {
            return;
        }
        backdrop.setCullHint(Spatial.CullHint.Always);
        boolean coop = frame.players().size() == 2;
        float timerX = coop ? 367 : 459;
        float scoreX = coop ? 555 : 895;
        card(timerX, 645, 174, 58, JADE);
        float clockX = timerX + 28;
        rounded(clockX - 11, 663, 22, 22, 11, GOLD, 2);
        rounded(clockX - 8, 666, 16, 16, 8, JADE, 3);
        rounded(clockX - 1, 674, 2, 6, 1, GOLD, 4);
        rounded(clockX, 673, 5, 2, 1, GOLD, 4);
        centered(String.format(Locale.ROOT, "%02d:%02d", frame.seconds() / 60, frame.seconds() % 60),
                timerX + 47, 649, 116, 50, 36, frame.seconds() <= 30 ? HEART : TEXT, 3);
        float scoreWidth = coop ? 187 : 209;
        card(scoreX, 645, scoreWidth, 58, JADE);
        centered("SKOR", scoreX + 7, 649, 58, 50, 17, MINT, 3);
        centered(String.format(Locale.ROOT, "%06d", frame.score()),
                scoreX + 65, 649, scoreWidth - 73, 50, 31, GOLD, 3);

        for (int i = 0; i < frame.players().size(); i++) {
            var player = frame.players().get(i);
            playerStatus(player, i, i == 0 ? 16 : 774);
            bombOptions(player, i, i == 0 ? 16 : 752, frame.state() == GameState.PLAYING);
        }
        objectives(frame, coop ? 376 : 421, coop ? 360 : 683);
        if (mode == PlayMode.DRACO_PRACTICE) {
            card(367, 69, 386, 36, JADE);
            String hint = frame.boss() != null && frame.boss().vulnerable()
                    ? "Ledakkan bom sekarang!" : DracoPracticeHint.text(frame.boss());
            centered(hint, 377, 73, 366, 28, 18, TEXT, 3);
        }
        if (frame.state() != GameState.PLAYING) {
            panel(355, 230, 410, 263);
            String title = switch (frame.state()) {
                case PAUSED -> "Dijeda";
                case WIN -> "Green Garden aman";
                case LOSE -> "Misi berakhir";
                default -> "";
            };
            centered(title, 375, 430, 370, 48, 34, TEXT, 3);
            if (frame.state() == GameState.PAUSED) {
                button(385, 375, 350, 46, "[Esc] Lanjut", "pause", true);
                musicButton(music, 459, 321);
            } else {
                centered("Skor akhir " + frame.score(), 375, 375, 370, 38, 23, GOLD, 3);
            }
            button(385, 256, 165, 46, "[R] Ulang", "restart", frame.state() != GameState.PAUSED);
            button(570, 256, 165, 46, "[M] Menu", "back", false);
        }
    }

    private void musicButton(GardenMusic.State state, float x, float y) {
        switch (state) {
            case ON -> button(x, y, 202, 40, "[F2] Audio aktif", "music", false);
            case OFF -> button(x, y, 202, 40, "[F2] Audio mati", "music", false);
            case UNAVAILABLE -> {
                card(x, y, 202, 40, JADE);
                centered("Audio tidak tersedia", x + 10, y + 4, 182, 32, 16, MUTED, 3);
            }
        }
    }

    private void playerStatus(GameSnapshot.PlayerStatus player, int index, float x) {
        ColorRGBA accent = index == 0 ? P1 : P2;
        card(x, 645, 330, 58, JADE);
        rounded(x + 10, 656, 44, 36, 5, accent, 2);
        centered("P" + (index + 1), x + 14, 660, 36, 28, 21, INK, 3);
        for (int i = 0; i < 5; i++) {
            heart(x + 72 + i * 20, 675, i < player.lives() ? HEART : QUIET);
        }
        centered("BOM " + player.activeBombs() + "/" + player.bombCapacity(), x + 164, 674, 156, 21, 18, TEXT, 3);
        centered("DAYA " + player.blastRange() + "/5"
                + (player.invulnerable() ? "  KEBAL" : ""), x + 164, 653, 156, 21, 16, MINT, 3);
    }

    private void bombOptions(GameSnapshot.PlayerStatus player, int index, float x, boolean playing) {
        ColorRGBA accent = index == 0 ? P1 : P2;
        List<InputKey> keys = index == 0 ? P1_SELECTION : P2_SELECTION;
        BombType[] types = BombType.values();
        for (int i = 0; i < types.length; i++) {
            BombType type = types[i];
            boolean unlocked = player.lives() > 0 && (type != BombType.REMOTE || player.remoteUnlocked());
            boolean selected = unlocked && type == player.selectedBomb();
            ColorRGBA fill = unlocked ? (selected ? accent : JADE) : QUIET;
            ColorRGBA textColor = selected ? INK : unlocked ? TEXT : MUTED;
            float left = x + i * 120;
            card(left, 17, 113, 45, fill);
            rounded(left + 8, 28, 23, 23, 11, INK, 2);
            centered(Integer.toString(i + (index == 0 ? 1 : 7)), left + 10, 30, 19, 19, 15, TEXT, 3);
            if (unlocked || type != BombType.REMOTE) {
                rounded(left + 38, 35, 10, 10, 5, unlocked ? bombColor(type) : BORDER, 2);
            } else {
                rounded(left + 39, 37, 8, 10, 4, MUTED, 2);
                rounded(left + 41, 38, 4, 7, 2, QUIET, 3);
                rounded(left + 37, 34, 12, 8, 2, MUTED, 4);
            }
            centered(switch (type) {
                case NORMAL -> "Normal";
                case PUMPED -> "Pumped";
                case REMOTE -> "Remote";
            }, left + 50, 22, 57, 35, 15, textColor, 3);
            if (playing && unlocked) {
                buttons.add(new Button(left, 17, 113, 45, keys.get(i).name()));
            }
        }
    }

    private void objectives(GameSnapshot frame, float x, float width) {
        float slot = width / 3;
        card(x, 17, width, 45, JADE);
        int normalEnemies = frame.enemiesLeft() - (frame.boss() == null ? 0 : 1);
        centered(normalEnemies + " musuh", x + 8, 21, slot - 16, 37, 19, TEXT, 3);
        if (frame.boss() == null) {
            centered("Draco kalah", x + slot + 8, 21, slot - 16, 37, 17, MINT, 3);
        } else {
            var boss = frame.boss();
            ColorRGBA statusColor = GardenDraco.statusColor(boss.vulnerable());
            String status = boss.vulnerable()
                    ? String.format(Locale.ROOT, "Rentan %.1fs", boss.vulnerableTenths() / 10.0) : "Kebal";
            centered("Draco " + boss.health() + "/" + boss.maxHealth(),
                    x + slot + 8, 40, slot - 16, 18, 15, TEXT, 3);
            centered(status, x + slot + 8, 25, slot - 16, 15, 16, statusColor, 3);
            rounded(x + slot + 12, 22, slot - 24, 3, 1.5f, QUIET, 2);
            rounded(x + slot + 12, 22, (slot - 24) * boss.health() / boss.maxHealth(),
                    3, 1.5f, statusColor, 3);
        }
        centered(frame.exitUnlocked() ? "Exit buka" : "Exit terkunci",
                x + slot * 2 + 8, 21, slot - 16, 37, 16, frame.exitUnlocked() ? MINT : MUTED, 3);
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
        rounded(x, y - 3, width, height + 3, 9, INK, 0);
        rounded(x, y, width, height, 8, BORDER, 0.5f);
        rounded(x + 2, y + 2, width - 4, height - 4, 6, fill, 1);
    }

    private void panel(float x, float y, float width, float height) {
        rounded(x - 1, y - 1, width + 2, height + 2, 15, BORDER, 0);
        rounded(x, y, width, height, 14, INK, 1);
    }

    private void button(float x, float y, float width, float height, String caption, String action, boolean primary) {
        rounded(x, y - 3, width, height + 3, 8, INK, 1);
        rounded(x, y, width, height, 7, primary ? TEXT : BORDER, 2);
        rounded(x + 2, y + 2, width - 4, height - 4, 5, primary ? GOLD : JADE, 3);
        centered(caption, x + 12, y + 4, width - 24, height - 8, 23, primary ? INK : TEXT, 4);
        buttons.add(new Button(x, y, width, height, action));
    }

    private void centered(String value, float x, float y, float width, float height, float size,
                          ColorRGBA color, float depth) {
        var labelText = new BitmapText(font);
        labelText.setColor(color);
        fitLabel(labelText, value, x, y, width, height, size, depth);
        layer.attachChild(labelText);
    }

    static void fitLabel(BitmapText label, String value, float x, float y, float width, float height,
                         float size, float depth) {
        label.setText(value);
        label.setSize(size);
        float fit = Math.min(width / label.getLineWidth(), height / label.getHeight());
        if (fit < 1) {
            label.setSize(size * fit);
        }
        // BitmapText berawal dari kiri atas, sementara slot memakai koordinat kiri bawah.
        label.setLocalTranslation(x + (width - label.getLineWidth()) / 2,
                y + (height + label.getHeight()) / 2, depth);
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
