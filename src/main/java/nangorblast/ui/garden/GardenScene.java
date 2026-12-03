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
    private static final Set<String> FOOT_ANCHORED_MODELS = Set.of("deeper", "draco", "enemy-patrol", "enemy-chase");
    private final Node board = new Node("Green Garden");
    private final Node terrain = new Node("Terrain");
    private final Node actors = new Node("Actors");
    private final GardenEffects effects;
    private final AssetManager assets;
    private final Map<String, Node> models = new HashMap<>();
    private final Map<Position, Spatial> blocks = new HashMap<>();
    private final Map<ActorKey, ActorVisual> sprites = new HashMap<>();
    private final Node exit = new Node("Exit");
    private final Spatial lock;
    private final Camera camera;
    private float elapsed;
    private float exitAge;
    private boolean exitUnlocked;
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
        effects = new GardenEffects(assets, board);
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
        tpf = Math.min(tpf, .1f);
        elapsed += tpf;
        if (frame.width() != width || frame.height() != height) {
            rebuild(frame);
        }
        blocks.entrySet().removeIf(entry -> {
            Character symbol = frame.blocks().get(entry.getKey());
            if (symbol != null && entry.getValue().getName().equals(MODELS.get(symbol))) {
                return false;
            }
            String removed = entry.getValue().getName();
            if (removed.equals("wood-crate") || removed.equals("reinforced-block")) {
                effects.breakBlock(entry.getKey(), removed.equals("reinforced-block"));
            }
            entry.getValue().removeFromParent();
            return true;
        });
        frame.blocks().forEach((tile, symbol) -> {
            if (!blocks.containsKey(tile)) {
                blocks.put(tile, place(terrain, MODELS.get(symbol), tile));
            }
        });
        updateExit(frame, tpf);
        var seen = new HashSet<ActorKey>();
        for (var sprite : frame.sprites()) {
            char symbol = sprite.symbol();
            int player = symbol == 'P' ? 0 : symbol == '2' ? 1 : -1;
            Position anchor = sprite.enemySpawn() == null ? sprite.position() : sprite.enemySpawn();
            ActorKey key = new ActorKey(symbol, player >= 0 || sprite.bomb() != null ? null : anchor,
                    sprite.bomb() != null ? sprite.bomb().id() : 0);
            if (!seen.add(key)) {
                continue;
            }
            ActorVisual visual = sprites.computeIfAbsent(key,
                    ignored -> actor(sprite, player, frame));
            updateSprite(visual, sprite, frame, player, tpf);
        }
        sprites.entrySet().removeIf(entry -> {
            if (seen.contains(entry.getKey())) {
                return false;
            }
            ActorVisual visual = entry.getValue();
            char symbol = entry.getKey().symbol();
            boolean pickup = "+fsrh".indexOf(symbol) >= 0;
            if (visual.draco != null) {
                visual.draco.fall();
            }
            if (pickup || "BCE".indexOf(symbol) >= 0) {
                effects.retire(visual.node, pickup, symbol == 'B');
            } else {
                visual.node.removeFromParent();
            }
            return true;
        });
        effects.update(tpf);
    }

    private void updateExit(GameSnapshot frame, float tpf) {
        exit.setLocalTranslation(frame.exit().x(), 0, frame.exit().y());
        if (!frame.exitUnlocked()) {
            if (lock.getParent() == null) {
                exit.attachChild(lock);
            }
            lock.setLocalScale(1);
            lock.setLocalTranslation(0, .025f, .22f);
            lock.setLocalRotation(Quaternion.IDENTITY);
            exitUnlocked = false;
            return;
        }
        if (!exitUnlocked) {
            exitUnlocked = true;
            exitAge = 0;
            effects.openExit(frame.exit());
        }
        exitAge += tpf;
        if (exitAge < .42f) {
            float t = exitAge / .42f;
            lock.setLocalScale(1 - t);
            lock.setLocalTranslation(0, .025f + .6f * t, .22f);
            lock.setLocalRotation(new Quaternion().fromAngleAxis(t * 4, Vector3f.UNIT_Y));
        } else {
            lock.removeFromParent();
        }
    }

    private ActorVisual actor(GameSnapshot.Sprite sprite, int player, GameSnapshot frame) {
        Position tile = sprite.position();
        char symbol = sprite.symbol();
        if (player >= 0) {
            var avatar = new GardenAvatar(assets, model("deeper"), this::model, player, frame.players().size() > 1);
            avatar.root().setLocalTranslation(tile.x(), 0.025f, tile.y());
            actors.attachChild(avatar.root());
            var visual = new ActorVisual(avatar.root(), tile);
            visual.avatar = avatar;
            return visual;
        }
        var node = new Node(MODELS.get(symbol));
        node.setLocalTranslation(tile.x(), .025f, tile.y());
        actors.attachChild(node);
        var visual = new ActorVisual(node, tile);
        if ("*^~".indexOf(symbol) >= 0) {
            node.setShadowMode(RenderQueue.ShadowMode.Off);
            boolean groundBlast = symbol != '^' || (frame.boss() != null && frame.boss().attack().equals("Fire Breath"));
            if (groundBlast) {
                node.attachChild(model(MODELS.get(symbol)));
            }
            visual.plume = effects.plume(symbol, frame.boss() == null ? "" : frame.boss().attack());
            node.attachChild(visual.plume);
        } else {
            Node body = model(MODELS.get(symbol));
            node.attachChild(body);
            if (symbol == 'B') {
                visual.draco = new GardenDraco(assets, node, body);
            } else if (sprite.bomb() != null && symbol != '@') {
                visual.fuse = effects.fuse();
                node.attachChild(visual.fuse);
            } else if (symbol == '!' || "+fsrh".indexOf(symbol) >= 0) {
                node.setShadowMode(RenderQueue.ShadowMode.Off);
            }
        }
        return visual;
    }

    private void updateSprite(ActorVisual actor, GameSnapshot.Sprite sprite, GameSnapshot frame, int player, float tpf) {
        Node visual = actor.node;
        actor.age += tpf;
        float lift = 0.025f;
        float yaw = yaw(sprite.direction());
        Vector3f position = visual.getLocalTranslation();
        float dx = sprite.position().x() - position.x;
        float dz = sprite.position().y() - position.z;
        float gap = dx * dx + dz * dz;
        boolean moving = gap > 0.0025f && gap < 2.5f;
        if (player >= 0 && moving && !sprite.position().equals(actor.lastTile)) {
            effects.footstep(actor.lastTile);
        }
        actor.lastTile = sprite.position();
        if (gap < 2.5f && gap > 0.0001f) {
            // Bahkan saat frame lambat, sisakan langkah agar perpindahan tidak melompat satu tile.
            float step = Math.min(tpf * 15, 0.55f);
            dx = position.x + dx * step;
            dz = position.z + dz * step;
        } else {
            dx = sprite.position().x();
            dz = sprite.position().y();
        }
        if ("+fsrh".indexOf(sprite.symbol()) >= 0) {
            lift = 0.095f + 0.055f * FastMath.sin(elapsed * 3.6f);
            yaw = elapsed * 1.3f;
        } else if (sprite.enemySpawn() != null && sprite.symbol() != 'B') {
            lift += (moving ? 0.13f : 0.045f) * Math.abs(FastMath.sin(elapsed * (moving ? 13 : 5)));
        }
        visual.setLocalTranslation(dx, lift, dz);
        if (actor.avatar != null) {
            actor.avatar.update(yaw, moving, frame.players().get(player), elapsed, tpf);
            return;
        }
        if (actor.draco != null && frame.boss() != null) {
            actor.draco.update(frame.boss(), tpf);
        } else if (sprite.bomb() != null) {
            animateBomb(actor, sprite.bomb(), moving, tpf);
            return;
        } else if (actor.plume != null) {
            effects.animatePlume(actor.plume, sprite.symbol(), actor.age);
            return;
        } else if (sprite.symbol() == '!') {
            float pulse = .94f + .06f * FastMath.sin(actor.age * 15);
            visual.setLocalScale(pulse, 1, pulse);
        } else if (sprite.enemySpawn() != null) {
            float hop = FastMath.sin(elapsed * (moving ? 13 : 5) + sprite.enemySpawn().x());
            visual.setLocalRotation(new Quaternion().fromAngles(hop * .10f, yaw, hop * (moving ? .14f : .048f)));
            visual.setLocalScale(1, 1 + hop * (moving ? .12f : .035f), 1);
            return;
        }
        visual.setLocalRotation(new Quaternion().fromAngleAxis(yaw, Vector3f.UNIT_Y));
    }

    private void animateBomb(ActorVisual actor, GameSnapshot.BombVisual bomb, boolean moving, float tpf) {
        Node node = actor.node;
        float pop = Math.min(1, actor.age / .19f);
        float bounce = .14f * FastMath.sin(pop * FastMath.PI);
        float tempo = bomb.fuseSeconds() > 0 && bomb.fuseSeconds() < .85f ? 25 : 9;
        float pulse = .04f * FastMath.sin(actor.age * tempo);
        node.setLocalScale(.64f + .36f * pop + pulse);
        node.move(0, bounce, 0);
        if (bomb.kickDirection() != null) {
            actor.rollYaw = yaw(bomb.kickDirection());
        }
        actor.roll = moving ? actor.roll + tpf * 13 : actor.roll * Math.max(0, 1 - tpf * 12);
        node.setLocalRotation(new Quaternion().fromAngles(FastMath.sin(actor.roll) * .47f, actor.rollYaw, 0));
        if (actor.fuse != null) {
            actor.fuse.setLocalScale(.52f + .21f * FastMath.sin(actor.age * (tempo + 12)));
        }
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
        effects.clear();
        exitUnlocked = false;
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

    void reset() {
        width = 0;
        height = 0;
        elapsed = 0;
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

    private record ActorKey(char symbol, Position anchor, long bombId) { }

    private static final class ActorVisual {
        private final Node node;
        private Position lastTile;
        private GardenAvatar avatar;
        private GardenDraco draco;
        private Node plume;
        private Geometry fuse;
        private float age;
        private float roll;
        private float rollYaw;

        private ActorVisual(Node node, Position lastTile) {
            this.node = node;
            this.lastTile = lastTile;
        }
    }
}
