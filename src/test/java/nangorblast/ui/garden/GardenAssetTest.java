package nangorblast.ui.garden;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.HashSet;
import java.util.Set;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.scene.plugins.gltf.GlbLoader;
import org.junit.jupiter.api.Test;

class GardenAssetTest {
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
}
