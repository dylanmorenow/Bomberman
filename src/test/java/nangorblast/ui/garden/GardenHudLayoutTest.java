package nangorblast.ui.garden;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.font.BitmapText;
import com.jme3.scene.Node;
import org.junit.jupiter.api.Test;

import nangorblast.bomb.BombType;
import nangorblast.boss.BossState;
import nangorblast.core.GameSnapshot;
import nangorblast.core.GameSnapshot.BossStatus;
import nangorblast.core.GameSnapshot.PlayerStatus;
import nangorblast.core.PlayMode;
import nangorblast.model.GameState;
import nangorblast.model.Position;

class GardenHudLayoutTest {
    @Test
    void centeredLabelsFitLobbyHelpAndPauseControls() {
        var root = new Node();
        var hud = new GardenHud(new DesktopAssetManager(true), root, PlayMode.COOP);
        hud.resize(960, 540);
        hud.menu(false, "", GardenMusic.State.ON);
        assertFits(root, "[1] Mulai", 57, 302, 326, 46);
        assertFits(root, "[F2] Audio aktif", 912, 650, 178, 32);
        hud.menu(true, "", GardenMusic.State.ON);
        assertFits(root, "Satu pemain hidup mencapai pintu keluar.", 48, 422, 374, 27);
        assertFits(root, "[Esc] Kembali", 79, 165, 312, 40);
        hud.play(frame(GameState.PAUSED, true), GardenMusic.State.UNAVAILABLE);
        assertFits(root, "Dijeda", 375, 430, 370, 48);
        assertFits(root, "[Esc] Lanjut", 397, 379, 326, 38);
        assertFits(root, "Audio tidak tersedia", 469, 325, 182, 32);
        assertFits(root, "[M] Menu", 582, 260, 141, 38);
    }

    @Test
    void coopHasRoomForLongScoresAndDracosDamageWindow() {
        var root = new Node();
        var hud = new GardenHud(new DesktopAssetManager(true), root, PlayMode.COOP);
        hud.play(frame(GameState.PLAYING, true), GardenMusic.State.ON);
        assertFits(root, "2147483647", 620, 649, 114, 50);
        assertFits(root, "Rentan 4.0s", 504, 25, 104, 15);
        assertFits(root, "Exit terkunci", 624, 21, 104, 37);
        hud.play(frame(GameState.PLAYING, false), GardenMusic.State.ON);
        assertFits(root, "Kebal", 504, 25, 104, 15);
    }

    private static GameSnapshot frame(GameState state, boolean vulnerable) {
        var player = new PlayerStatus(3, 2, 1, 5, BombType.NORMAL, false, true);
        return new GameSnapshot(state, 300, Integer.MAX_VALUE, 14, 10, Map.of(), new Position(12, 1),
                false, List.of(), List.of(player, player), 6,
                new BossStatus(8, 8, 1, vulnerable, BossState.COOLDOWN, "", vulnerable ? 40 : 0), 0);
    }

    private static void assertFits(Node root, String value, float x, float y, float width, float height) {
        var layer = (Node) root.getChild("HUD");
        var label = layer.getChildren().stream()
                .filter(BitmapText.class::isInstance)
                .map(BitmapText.class::cast)
                .filter(text -> text.getText().equals(value))
                .findFirst().orElseThrow();
        assertTrue(label.getLineWidth() <= width + .01f, value);
        assertTrue(label.getHeight() <= height + .01f, value);
        assertEquals(x + width / 2, label.getLocalTranslation().x + label.getLineWidth() / 2, .01f, value);
        assertEquals(y + height / 2, label.getLocalTranslation().y - label.getHeight() / 2, .01f, value);
    }
}
