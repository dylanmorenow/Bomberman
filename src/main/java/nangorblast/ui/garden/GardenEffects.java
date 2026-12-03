package nangorblast.ui.garden;

import java.util.ArrayList;
import java.util.List;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Box;
import com.jme3.scene.shape.Sphere;
import com.jme3.scene.shape.Torus;

import nangorblast.model.Position;

/** Efek arena mengikuti umur visualnya dan berhenti saat simulasi dijeda. */
final class GardenEffects {
    private static final Mesh SPARK = new Sphere(6, 8, 0.095f);
    private static final Mesh SHARD = new Box(0.08f, 0.075f, 0.065f);
    private static final Mesh RING = new Torus(20, 8, 0.027f, 0.41f);
    private final Node layer = new Node("Efek arena");
    private final List<Transient> transients = new ArrayList<>();
    private final Material amber;
    private final Material flame;
    private final Material wind;
    private final Material wood;
    private final Material stone;
    private final Material jade;

    GardenEffects(AssetManager assets, Node parent) {
        parent.attachChild(layer);
        layer.setShadowMode(RenderQueue.ShadowMode.Off);
        amber = color(assets, 1, .67f, .15f);
        flame = color(assets, .95f, .23f, .035f);
        wind = color(assets, .44f, .83f, .88f);
        wood = color(assets, .43f, .21f, .072f);
        stone = color(assets, .47f, .36f, .20f);
        jade = color(assets, .31f, .86f, .47f);
    }

    Node plume(char symbol, String attack) {
        var plume = new Node("Lingkar dan partikel");
        boolean gust = symbol == '~';
        boolean strike = symbol == '^' && !attack.equals("Fire Breath");
        Material edge = gust ? wind : amber;
        var ring = geometry(RING, edge);
        ring.rotate(FastMath.HALF_PI, 0, 0);
        plume.attachChild(ring);
        for (int i = 0; i < 5; i++) {
            plume.attachChild(geometry(SPARK, gust ? wind : i % 2 == 0 || strike ? amber : flame));
        }
        plume.setShadowMode(RenderQueue.ShadowMode.Off);
        return plume;
    }

    void animatePlume(Node plume, char symbol, float age) {
        boolean blast = symbol == '*';
        boolean gust = symbol == '~';
        float life = blast ? .50f : .78f;
        float t = Math.min(age / life, 1);
        Spatial ring = plume.getChild(0);
        ring.setLocalScale(.23f + t * 1.12f, .23f + t * 1.12f, Math.max(.02f, 1 - t));
        ring.setLocalTranslation(0, .045f + .04f * t, 0);
        for (int i = 1; i < plume.getQuantity(); i++) {
            Spatial spark = plume.getChild(i);
            float angle = i * FastMath.TWO_PI / (plume.getQuantity() - 1) + (gust ? t * 3 : 0);
            float spread = t * (gust ? .51f : .36f);
            float arc = FastMath.sin(FastMath.PI * t);
            spark.setLocalTranslation(FastMath.cos(angle) * spread,
                    .12f + arc * (gust ? .19f : .46f) + (i % 2) * .07f, FastMath.sin(angle) * spread);
            float size = Math.max(.001f, (1 - t) * (.55f + .35f * arc));
            spark.setLocalScale(size, size * (gust ? .45f : 1.45f), size);
        }
    }

    void breakBlock(Position pos, boolean reinforced) {
        scatter(pos, reinforced ? stone : wood, SHARD, .48f, 5);
    }

    void openExit(Position pos) {
        scatter(pos, jade, SPARK, .86f, 7);
    }

    void footstep(Position pos) {
        scatter(pos, stone, SPARK, .22f, 2);
    }

    Geometry fuse() {
        var spark = geometry(SPARK, amber);
        spark.setLocalTranslation(0, .48f, 0);
        return spark;
    }

    void retire(Spatial node, boolean pickup, boolean boss) {
        float length = boss ? .88f : .36f;
        Vector3f origin = node.getLocalTranslation().clone();
        layer.attachChild(node);
        transients.add(new Transient(node, origin,
                new Vector3f(0, pickup ? 2.15f : boss ? 0 : .75f, 0), length, boss ? -.65f : 0));
    }

    void update(float tpf) {
        transients.removeIf(bit -> {
            bit.age += tpf;
            float t = bit.age / bit.length;
            if (t >= 1) {
                bit.node.removeFromParent();
                return true;
            }
            bit.node.setLocalTranslation(bit.origin.x + bit.velocity.x * bit.age,
                    bit.origin.y + bit.velocity.y * bit.age - bit.gravity * bit.age * bit.age,
                    bit.origin.z + bit.velocity.z * bit.age);
            bit.node.setLocalScale(Math.min(1, (1 - t) * 2.4f));
            bit.node.setLocalRotation(new Quaternion().fromAngles(t * 1.1f, bit.yaw + t * .85f, t * .58f));
            return false;
        });
    }

    void clear() {
        transients.clear();
        layer.detachAllChildren();
    }

    private void scatter(Position pos, Material material, Mesh mesh, float duration, int count) {
        for (int i = 0; i < count; i++) {
            float angle = i * FastMath.TWO_PI / count;
            var part = geometry(mesh, material);
            var origin = new Vector3f(pos.x(), .25f, pos.y());
            layer.attachChild(part);
            var velocity = new Vector3f(FastMath.cos(angle) * .8f, 1.0f + .22f * (i % 3), FastMath.sin(angle) * .8f);
            transients.add(new Transient(part, origin, velocity, duration, 1.9f));
        }
    }

    private static Geometry geometry(Mesh mesh, Material material) {
        var geometry = new Geometry("Efek", mesh);
        geometry.setMaterial(material);
        return geometry;
    }

    private static Material color(AssetManager assets, float r, float g, float b) {
        var material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        material.setColor("Color", new ColorRGBA(r, g, b, 1));
        return material;
    }

    private static final class Transient {
        private final Spatial node;
        private final Vector3f origin;
        private final Vector3f velocity;
        private final float length;
        private final float gravity;
        private final float yaw;
        private float age;

        private Transient(Spatial node, Vector3f origin, Vector3f velocity, float length, float gravity) {
            this.node = node;
            this.origin = origin;
            this.velocity = velocity;
            this.length = length;
            this.gravity = gravity;
            this.yaw = node.getLocalRotation().toAngles(null)[1];
        }
    }
}
