package nangorblast.ui.garden;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.jme3.asset.AssetManager;
import com.jme3.bounding.BoundingBox;
import com.jme3.light.AmbientLight;
import com.jme3.light.DirectionalLight;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.renderer.ViewPort;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Box;
import com.jme3.scene.shape.Torus;
import com.jme3.scene.plugins.gltf.GlbLoader;
import com.jme3.shadow.DirectionalLightShadowRenderer;
import com.jme3.shadow.EdgeFilteringMode;

import nangorblast.core.GameSnapshot;
import nangorblast.model.Direction;
import nangorblast.model.Position;

/** Menggambar tile dan actor dari snapshot yang sama dengan CLI. */
final class GardenScene {
    static final Map<Character, String> MODELS = Map.ofEntries(
            Map.entry('#', "stone-block"), Map.entry('D', "wood-crate"), Map.entry('R', "reinforced-block"),
            Map.entry('P', "deeper"), Map.entry('2', "deeper"), Map.entry('E', "enemy-patrol"),
            Map.entry('C', "enemy-chase"), Map.entry('B', "draco"),
            Map.entry('o', "normal-bomb"), Map.entry('O', "pumped-bomb"), Map.entry('@', "remote-bomb"),
            Map.entry('+', "powerup-bomb"), Map.entry('f', "powerup-fire"), Map.entry('s', "powerup-speed"),
            Map.entry('r', "powerup-remote"), Map.entry('h', "powerup-heart"),
            Map.entry('!', "warning-tile"), Map.entry('*', "explosion-tile"),
            Map.entry('^', "explosion-tile"), Map.entry('~', "gust-tile"));
    static final String ASSETS = "assets/green-garden/3d/";
    private static final Set<String> FOOT_ANCHORED_MODELS = Set.of("draco", "enemy-patrol", "enemy-chase");
    private final Node board = new Node("Green Garden");
    private final Node terrain = new Node("Terrain");
    private final Node actors = new Node("Actors");
    private final AssetManager assets;
    private final Map<String, Node> models = new HashMap<>();
    private final Map<Position, Spatial> blocks = new HashMap<>();
    private final Map<ActorKey, Spatial> sprites = new HashMap<>();
    private final Node exit = new Node("Exit");
    private final Spatial lock;
    private final Camera camera;
    private float elapsed;
    private int width;
    private int height;

    GardenScene(AssetManager assets, Node root, Camera camera, ViewPort viewport) {
        this.assets = assets;
        this.camera = camera;
        assets.registerLoader(GlbLoader.class, "glb");
        lock = model("exit-lock");
        lock.setLocalTranslation(0, 0.025f, 0.22f);
        root.attachChild(board);
        board.attachChild(terrain);
        board.attachChild(actors);
        exit.attachChild(model("exit-arch"));
        board.addLight(new AmbientLight(new ColorRGBA(0.36f, 0.44f, 0.42f, 1)));
        var sun = new DirectionalLight(new Vector3f(-0.57f, -0.75f, -0.36f).normalizeLocal(),
                new ColorRGBA(0.94f, 0.83f, 0.65f, 1));
        board.addLight(sun);
        board.addLight(new DirectionalLight(new Vector3f(0.40f, -0.36f, 0.71f).normalizeLocal(),
                new ColorRGBA(0.13f, 0.27f, 0.24f, 1)));
        var shadows = new DirectionalLightShadowRenderer(assets, 2048, 1);
        shadows.setLight(sun);
        shadows.setEdgeFilteringMode(EdgeFilteringMode.PCF4);
        shadows.setShadowIntensity(0.39f);
        viewport.addProcessor(shadows);
        board.setShadowMode(RenderQueue.ShadowMode.CastAndReceive);
    }

    void update(GameSnapshot frame, float tpf) {
        elapsed += tpf;
        if (frame.width() != width || frame.height() != height) {
            rebuild(frame);
        }
        blocks.entrySet().removeIf(entry -> {
            Character symbol = frame.blocks().get(entry.getKey());
            if (symbol != null && entry.getValue().getName().equals(MODELS.get(symbol))) {
                return false;
            }
            entry.getValue().removeFromParent();
            return true;
        });
        frame.blocks().forEach((tile, symbol) -> {
            if (!blocks.containsKey(tile)) {
                blocks.put(tile, place(terrain, MODELS.get(symbol), tile));
            }
        });
        exit.setLocalTranslation(frame.exit().x(), 0, frame.exit().y());
        if (frame.exitUnlocked()) {
            lock.removeFromParent();
        } else if (lock.getParent() == null) {
            exit.attachChild(lock);
        }
        var seen = new HashSet<ActorKey>();
        for (var sprite : frame.sprites()) {
            char symbol = sprite.symbol();
            boolean soloModel = symbol == 'P' || symbol == '2' || symbol == 'B';
            ActorKey key = new ActorKey(symbol, soloModel ? null : sprite.position());
            if (!seen.add(key)) {
                continue;
            }
            Spatial visual = sprites.computeIfAbsent(key,
                    ignored -> actor(symbol, sprite.position()));
            updateSprite(visual, sprite, frame, tpf);
        }
        sprites.entrySet().removeIf(entry -> {
            if (seen.contains(entry.getKey())) {
                return false;
            }
            entry.getValue().removeFromParent();
            return true;
        });
    }

    private Spatial actor(char symbol, Position tile) {
        Node visual = place(actors, MODELS.get(symbol), tile);
        if (symbol == '2') {
            var marker = new Geometry("Player 2 marker", new Torus(28, 8, 0.018f, 0.31f));
            var material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
            material.setColor("Color", new ColorRGBA(0.39f, 0.84f, 1f, 1f));
            marker.setMaterial(material);
            marker.rotate(FastMath.HALF_PI, 0, 0);
            marker.setShadowMode(RenderQueue.ShadowMode.Off);
            visual.attachChild(marker);
        }
        return visual;
    }

    private void updateSprite(Spatial visual, GameSnapshot.Sprite sprite, GameSnapshot frame, float tpf) {
        float lift = 0.025f;
        float yaw = yaw(sprite.direction());
        if ("+fsrh".indexOf(sprite.symbol()) >= 0) {
            lift = 0.095f + 0.055f * FastMath.sin(elapsed * 3.6f);
            yaw = elapsed * 1.3f;
        }
        var target = new Vector3f(sprite.position().x(), lift, sprite.position().y());
        if (visual.getLocalTranslation().distanceSquared(target) < 1.3f) {
            target = visual.getLocalTranslation().clone().interpolateLocal(target, Math.min(tpf * 13, 1));
        }
        visual.setLocalTranslation(target);
        if (sprite.symbol() == 'B' && frame.boss() != null && frame.boss().vulnerable()) {
            lift = 0.89f + 0.055f * FastMath.sin(elapsed * 17);
            visual.setLocalScale(lift);
        } else if (sprite.symbol() == '!') {
            visual.setLocalScale(0.94f + 0.06f * FastMath.sin(elapsed * 14));
        } else {
            visual.setLocalScale(1);
        }
        int player = sprite.symbol() == 'P' ? 0 : sprite.symbol() == '2' ? 1 : -1;
        boolean flicker = player >= 0 && frame.players().get(player).invulnerable()
                && ((int) (elapsed * 12) & 1) == 0;
        visual.setCullHint(flicker ? Spatial.CullHint.Always : Spatial.CullHint.Inherit);
        visual.setLocalRotation(new Quaternion().fromAngleAxis(yaw, Vector3f.UNIT_Y));
    }

    private static float yaw(Direction direction) {
        if (direction == null) {
            return 0;
        }
        return switch (direction) {
            case DOWN -> 0;
            case LEFT -> -FastMath.HALF_PI;
            case UP -> FastMath.PI;
            case RIGHT -> FastMath.HALF_PI;
        };
    }

    private void rebuild(GameSnapshot frame) {
        width = frame.width();
        height = frame.height();
        terrain.detachAllChildren();
        actors.detachAllChildren();
        blocks.clear();
        sprites.clear();
        terrain.attachChild(GardenSurroundings.create(assets, width, height));
        float centerX = (width - 1) * 0.5f;
        float centerZ = (height - 1) * 0.5f;
        var platform = new Geometry("Arena base", new Box(width / 2f + 0.12f, 0.18f, height / 2f + 0.12f));
        var material = new Material(assets, "Common/MatDefs/Light/PBRLighting.j3md");
        material.setColor("BaseColor", new ColorRGBA(0.09f, 0.22f, 0.17f, 1));
        material.setFloat("Roughness", 0.93f);
        platform.setMaterial(material);
        platform.setLocalTranslation(centerX, -0.181f, centerZ);
        terrain.attachChild(platform);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                place(terrain, "floor-tile", new Position(x, y)).setShadowMode(RenderQueue.ShadowMode.Receive);
            }
        }
        terrain.attachChild(exit);
        resize();
    }

    void resize() {
        if (width == 0) {
            return;
        }
        float aspect = (float) camera.getWidth() / Math.max(1, camera.getHeight());
        float halfHeight = Math.max(height * 0.48f, width * 0.59f / aspect);
        float centerX = (width - 1) * 0.5f;
        float centerZ = (height - 1) * 0.5f;
        camera.setParallelProjection(true);
        camera.setFrustum(0.1f, 80, -halfHeight * aspect, halfHeight * aspect, halfHeight, -halfHeight);
        // Arah kamera sejajar kolom agar gerak kiri dan kanan tetap horizontal.
        camera.setLocation(new Vector3f(centerX, 13.6f, centerZ + 15.3f));
        camera.lookAt(new Vector3f(centerX, 0, centerZ), Vector3f.UNIT_Y);
    }

    private Node place(Node parent, String asset, Position tile) {
        var visual = model(asset);
        if (asset.endsWith("-tile") || asset.startsWith("powerup-")) {
            visual.setShadowMode(RenderQueue.ShadowMode.Off);
        }
        visual.setLocalTranslation(tile.x(), 0, tile.y());
        parent.attachChild(visual);
        return visual;
    }

    private Node model(String name) {
        return models.computeIfAbsent(name, this::load).clone(false);
    }

    private Node load(String name) {
        Spatial asset = assets.loadModel(ASSETS + name + ".glb");
        // Pivot kaki menjaga posisi tile saat sayap atau ekor ikut berputar.
        if (!FOOT_ANCHORED_MODELS.contains(name)) {
            asset.updateGeometricState();
            var bounds = (BoundingBox) asset.getWorldBound();
            Vector3f center = bounds.getCenter();
            asset.move(-center.x, bounds.getYExtent() - center.y, -center.z);
        }
        var pivot = new Node(name);
        pivot.attachChild(asset);
        return pivot;
    }

    private record ActorKey(char symbol, Position tile) { }
}
