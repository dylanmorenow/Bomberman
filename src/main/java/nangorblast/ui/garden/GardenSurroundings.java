package nangorblast.ui.garden;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Box;
import com.jme3.scene.shape.Sphere;

/** Pelataran dan tanaman yang mengelilingi grid permainan. */
final class GardenSurroundings {
    private GardenSurroundings() { }

    static Node create(AssetManager assets, int width, int height) {
        var garden = new Node("Garden surroundings");
        var grass = surface(assets, 0.075f, 0.24f, 0.14f);
        var clay = surface(assets, 0.29f, 0.16f, 0.082f);
        var stone = surface(assets, 0.31f, 0.41f, 0.32f);
        var stoneLight = surface(assets, 0.36f, 0.46f, 0.36f);
        var leafDark = surface(assets, 0.075f, 0.31f, 0.13f);
        var leafLight = surface(assets, 0.27f, 0.47f, 0.13f);
        var gold = surface(assets, 0.76f, 0.43f, 0.085f);
        float middleX = (width - 1) * 0.5f;
        float middleZ = (height - 1) * 0.5f;

        slab(garden, "Garden lawn", grass, middleX, -0.66f, middleZ, width / 2f + 24, 0.28f, height / 2f + 20);
        slab(garden, "Garden foundation", clay, middleX, -0.38f, middleZ,
                width / 2f + 1.45f, 0.17f, height / 2f + 1.38f);
        for (int x = -1; x <= width; x++) {
            Material paving = (x & 1) == 0 ? stone : stoneLight;
            slab(garden, "Rear walk", paving, x, -0.24f, -1.10f, 0.47f, 0.06f, 0.40f);
            slab(garden, "Front walk", paving, x, -0.24f, height + 0.10f, 0.47f, 0.06f, 0.40f);
        }
        for (int y = 0; y < height; y++) {
            Material paving = (y & 1) == 0 ? stoneLight : stone;
            slab(garden, "West walk", paving, -1.06f, -0.24f, y, 0.39f, 0.06f, 0.47f);
            slab(garden, "East walk", paving, width + 0.06f, -0.24f, y, 0.39f, 0.06f, 0.47f);
        }

        var leaves = new Sphere(7, 10, 1);
        shrub(garden, leaves, leafDark, leafLight, gold, -1.22f, -1.36f, 1.08f);
        shrub(garden, leaves, leafDark, leafLight, gold, middleX - 0.72f, -1.58f, 1.20f);
        shrub(garden, leaves, leafDark, leafLight, gold, middleX + 0.36f, -1.48f, 0.86f);
        shrub(garden, leaves, leafDark, leafLight, gold, width + 0.26f, -1.34f, 1.15f);
        shrub(garden, leaves, leafDark, leafLight, gold, -1.36f, 2.65f, 0.87f);
        shrub(garden, leaves, leafDark, leafLight, gold, width + 0.31f, 4.53f, 0.94f);
        shrub(garden, leaves, leafDark, leafLight, gold, -1.23f, height + 0.47f, 0.77f);
        shrub(garden, leaves, leafDark, leafLight, gold, width + 0.21f, height + 0.46f, 0.83f);
        shrub(garden, leaves, leafDark, leafLight, gold, middleX - 1.72f, height + 0.77f, 0.77f);
        shrub(garden, leaves, leafDark, leafLight, gold, middleX + 2.52f, height + 0.71f, 0.91f);
        return garden;
    }

    private static void shrub(Node garden, Sphere mesh, Material dark, Material light, Material gold,
                              float x, float z, float size) {
        var plant = new Node("Wild fern");
        plant.setLocalTranslation(x, -0.27f, z);
        plant.setLocalScale(size);
        for (int blade = 0; blade < 9; blade++) {
            float yaw = blade * FastMath.TWO_PI / 9f;
            boolean upright = (blade & 1) == 0;
            var leaf = new Geometry("Fern leaf", mesh);
            leaf.setMaterial(upright ? light : dark);
            leaf.setLocalScale(0.082f, 0.035f, upright ? 0.38f : 0.32f);
            leaf.rotate(upright ? -0.87f : -0.41f, yaw, 0);
            leaf.setLocalTranslation(FastMath.sin(yaw) * 0.20f, upright ? 0.30f : 0.18f,
                    FastMath.cos(yaw) * 0.20f);
            plant.attachChild(leaf);
        }
        var bud = new Geometry("Golden bud", mesh);
        bud.setMaterial(gold);
        bud.setLocalScale(0.10f, 0.12f, 0.10f);
        bud.setLocalTranslation(0, 0.38f, 0);
        plant.attachChild(bud);
        garden.attachChild(plant);
    }

    private static void slab(Node garden, String name, Material material, float x, float y, float z,
                             float halfWidth, float halfHeight, float halfDepth) {
        var geometry = new Geometry(name, new Box(halfWidth, halfHeight, halfDepth));
        geometry.setMaterial(material);
        geometry.setLocalTranslation(x, y, z);
        geometry.setShadowMode(RenderQueue.ShadowMode.Receive);
        garden.attachChild(geometry);
    }

    private static Material surface(AssetManager assets, float red, float green, float blue) {
        var material = new Material(assets, "Common/MatDefs/Light/PBRLighting.j3md");
        material.setColor("BaseColor", new ColorRGBA(red, green, blue, 1));
        material.setFloat("Roughness", 0.94f);
        return material;
    }
}
