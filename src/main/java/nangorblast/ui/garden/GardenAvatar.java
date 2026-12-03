package nangorblast.ui.garden;

import java.util.Set;
import java.util.function.Function;

import com.jme3.anim.AnimComposer;
import com.jme3.asset.AssetManager;
import com.jme3.font.BitmapText;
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
import com.jme3.scene.control.BillboardControl;
import com.jme3.scene.shape.Sphere;
import com.jme3.scene.shape.Torus;

import nangorblast.bomb.BombType;
import nangorblast.core.GameSnapshot;

/** Tampilan Deeper, animasi, dan bom yang sedang dibawa. */
final class GardenAvatar {
    private final Node root = new Node("Deeper");
    private final Node heading = new Node("Heading");
    private final Node carrier = new Node("Carried bomb");
    private final Geometry bombMarker;
    private final Function<String, Node> model;
    private final AnimComposer animation;
    private final Quaternion targetRotation = new Quaternion();
    private final Quaternion rotation = new Quaternion();
    private BombType selectedBomb;
    private String currentClip;
    private int lives = -1;
    private int placed;
    private float recoil;
    private float placement;

    GardenAvatar(AssetManager assets, Node body, Function<String, Node> model, int player, boolean coop) {
        this.model = model;
        root.attachChild(heading);
        heading.attachChild(body);
        heading.attachChild(carrier);
        // Label dan cincin tetap terbaca saat badan berbelok atau berkedip.
        bombMarker = marker(assets, "Pilihan bom", new Torus(28, 8, 0.016f, 0.35f), ColorRGBA.White);
        root.attachChild(bombMarker);
        bombMarker.rotate(FastMath.HALF_PI, 0, 0);
        bombMarker.setLocalTranslation(0, 0.026f, 0);
        if (coop) {
            addPlayerLabel(assets, player);
        }
        animation = findAnimation(body);
        animation.action("Walk").setSpeed(1.45);
        play("Idle");
    }

    Node root() {
        return root;
    }

    void update(float yaw, boolean walking, GameSnapshot.PlayerStatus player, float elapsed, float tpf) {
        targetRotation.fromAngleAxis(yaw, Vector3f.UNIT_Y);
        rotation.slerp(targetRotation, Math.min(tpf * 16, 1));
        heading.setLocalRotation(rotation);
        animation.setGlobalSpeed(tpf > 0 ? 1 : 0);
        play(walking ? "Walk" : "Idle");
        if (lives >= 0 && player.lives() < lives) {
            recoil = .26f;
        }
        if (player.activeBombs() > placed) {
            placement = .24f;
        }
        lives = player.lives();
        placed = player.activeBombs();
        recoil = Math.max(0, recoil - tpf);
        placement = Math.max(0, placement - tpf);
        float squash = .16f * recoil / .26f + .09f * placement / .24f;
        heading.setLocalScale(1 + squash * .42f, 1 - squash, 1 + squash * .42f);

        if (selectedBomb != player.selectedBomb()) {
            selectedBomb = player.selectedBomb();
            String asset = switch (selectedBomb) {
                case NORMAL -> "normal-bomb";
                case PUMPED -> "pumped-bomb";
                case REMOTE -> "remote-bomb";
            };
            carrier.detachAllChildren();
            var bomb = model.apply(asset);
            bomb.setLocalScale(0.47f);
            carrier.attachChild(bomb);
            bombMarker.getMaterial().setColor("Color", GardenHud.bombColor(selectedBomb));
        }
        float bob = walking ? 0.032f * FastMath.sin(elapsed * 16) : 0.018f * FastMath.sin(elapsed * 4);
        carrier.setLocalTranslation(-0.37f, 0.43f + bob - placement * .8f, 0.19f);
        boolean flicker = player.invulnerable() && ((int) (elapsed * 12) & 1) == 0;
        heading.setCullHint(flicker ? Spatial.CullHint.Always : Spatial.CullHint.Inherit);
    }

    private void play(String clip) {
        if (!clip.equals(currentClip)) {
            animation.setCurrentAction(clip);
            currentClip = clip;
        }
    }

    private void addPlayerLabel(AssetManager assets, int player) {
        ColorRGBA accent = player == 0 ? GardenHud.P1 : GardenHud.P2;
        var stripe = marker(assets, "Warna pemain", new Torus(28, 8, 0.024f, 0.43f), accent);
        stripe.rotate(FastMath.HALF_PI, 0, 0);
        stripe.setLocalTranslation(0, 0.027f, 0);
        root.attachChild(stripe);

        var badge = new Node("Identitas pemain");
        var billboard = new BillboardControl();
        billboard.setAlignment(BillboardControl.Alignment.Screen);
        badge.addControl(billboard);
        badge.setShadowMode(RenderQueue.ShadowMode.Off);
        badge.setLocalTranslation(0, 1.32f, 0);
        var background = marker(assets, "Latar label", new Sphere(12, 16, 0.19f), ColorRGBA.White);
        background.setLocalScale(1.18f, 0.84f, 0.12f);
        badge.attachChild(background);
        var text = new BitmapText(assets.loadFont(GardenHud.UI + "canopy.fnt"));
        text.setText("P" + (player + 1));
        text.setColor(new ColorRGBA(0.08f, 0.13f, 0.18f, 1));
        text.setLocalScale(0.009f);
        text.setLocalTranslation(-text.getLineWidth() * 0.0045f, 0.125f, 0.04f);
        badge.attachChild(text);
        root.attachChild(badge);
    }

    private static Geometry marker(AssetManager assets, String name, Mesh mesh, ColorRGBA color) {
        var geometry = new Geometry(name, mesh);
        var material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        material.setColor("Color", color);
        geometry.setMaterial(material);
        geometry.setShadowMode(RenderQueue.ShadowMode.Off);
        return geometry;
    }

    static AnimComposer findAnimation(Spatial body) {
        var clips = new AnimComposer[1];
        body.depthFirstTraversal(spatial -> {
            AnimComposer composer = spatial.getControl(AnimComposer.class);
            if (composer != null) {
                clips[0] = composer;
            }
        });
        if (clips[0] == null || !clips[0].getAnimClipsNames().containsAll(Set.of("Idle", "Walk"))) {
            throw new IllegalStateException("Model Deeper harus memiliki animasi Idle dan Walk");
        }
        return clips[0];
    }
}
