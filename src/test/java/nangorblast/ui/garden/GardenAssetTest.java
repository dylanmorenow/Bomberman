package nangorblast.ui.garden;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.Set;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.scene.plugins.gltf.GlbLoader;
import org.junit.jupiter.api.Test;

class GardenAssetTest {
    @Test
    void dracoHasAnIndependentClipForEachAttackAndRecovery() {
        var assets = new DesktopAssetManager(true);
        assets.registerLoader(GlbLoader.class, "glb");
        var draco = assets.loadModel(GardenScene.ASSETS + "draco.glb");
        var composer = GardenDraco.findAnimation(draco);
        assertEquals(Set.of("Idle", "Warning", "Bite", "Breath", "Gust", "Swoop", "Recover", "Fall"),
                Set.copyOf(composer.getAnimClipsNames()));
    }

    @Test
    void jungleLobbyLoadsItsIllustrationWordmarkAndCustomFont() {
        var assets = new DesktopAssetManager(true);
        assertNotNull(assets.loadTexture(GardenHud.UI + "lobby.jpg"));
        assertNotNull(assets.loadTexture(GardenHud.UI + "wordmark.png"));
        assertNotNull(assets.loadFont(GardenHud.UI + "canopy.fnt").getCharSet().getCharacter('A'));
    }

    @Test
    void everyModelUsedByTheArenaLoadsFromTheDistributionResources() {
        var assets = new DesktopAssetManager(true);
        assets.registerLoader(GlbLoader.class, "glb");
        var models = new HashSet<>(GardenScene.MODELS.values());
        models.addAll(Set.of("floor-tile", "exit-arch", "exit-lock"));
        for (String model : models) {
            var spatial = assets.loadModel(GardenScene.ASSETS + model + ".glb");
            spatial.updateGeometricState();
            assertNotNull(spatial.getWorldBound(), model);
        }
    }

    @Test
    void coopAvatarsCanPlayDifferentClipsOnTheSameModel() {
        var assets = new DesktopAssetManager(true);
        assets.registerLoader(GlbLoader.class, "glb");
        var model = assets.loadModel(GardenScene.ASSETS + "deeper.glb");
        var p1 = GardenAvatar.findAnimation(model.clone(false));
        var p2 = GardenAvatar.findAnimation(model.clone(false));
        assertNotSame(p1, p2);
        assertNotSame(p1.action("Walk"), p2.action("Walk"));
        p1.setCurrentAction("Walk");
        p2.setCurrentAction("Idle");
        assertEquals(p1.action("Walk"), p1.getCurrentAction());
        assertEquals(p2.action("Idle"), p2.getCurrentAction());
    }
}
