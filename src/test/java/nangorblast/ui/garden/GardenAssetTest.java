package nangorblast.ui.garden;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.font.BitmapText;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.plugins.gltf.GlbLoader;
import org.junit.jupiter.api.Test;

import nangorblast.boss.BossState;
import nangorblast.core.GameSnapshot.BossStatus;

class GardenAssetTest {
    @Test
    void dracoHasAnIndependentClipForEachAttackAndRecovery() {
        var assets = new DesktopAssetManager(true);
        assets.registerLoader(GlbLoader.class, "glb");
        var draco = assets.loadModel(GardenScene.ASSETS + "draco.glb");
        var composer = GardenDraco.findAnimation(draco);
        assertEquals(Set.of("Flight", "Warning", "Bite", "Breath", "Gust", "Swoop", "Recover", "Fall"),
                Set.copyOf(composer.getAnimClipsNames()));
    }

    @Test
    void dracoFliesWhenProtectedAndMarksTheDamageWindowOnLanding() {
        var assets = new DesktopAssetManager(true);
        assets.registerLoader(GlbLoader.class, "glb");
        var actor = new Node();
        var body = new Node();
        actor.attachChild(body);
        body.attachChild(assets.loadModel(GardenScene.ASSETS + "draco.glb"));
        var visual = new GardenDraco(assets, actor, body);
        var badge = (Node) actor.getChild("Status Draco");
        var status = (BitmapText) badge.getChild(2);
        var ring = actor.getChild("Lingkar sasaran Draco");
        var composer = GardenDraco.findAnimation(body);

        var protectedBoss = new BossStatus(8, 8, 1, false, BossState.COOLDOWN, "", 0);
        visual.update(protectedBoss, .1f);
        assertEquals("KEBAL", status.getText());
        assertEquals(composer.action("Flight"), composer.getCurrentAction());
        assertEquals(Spatial.CullHint.Always, ring.getLocalCullHint());
        assertTrue(body.getLocalTranslation().y > .2f);

        var vulnerableBoss = new BossStatus(8, 8, 1, true, BossState.COOLDOWN, "", 40);
        visual.update(vulnerableBoss, .1f);
        assertEquals("RENTAN", status.getText());
        assertEquals(composer.action("Recover"), composer.getCurrentAction());
        assertEquals(Spatial.CullHint.Inherit, ring.getLocalCullHint());
        assertEquals(0, body.getLocalTranslation().y, .01f);

        visual.update(protectedBoss, .1f);
        assertEquals("KEBAL", status.getText());
        assertEquals(Spatial.CullHint.Always, ring.getLocalCullHint());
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
