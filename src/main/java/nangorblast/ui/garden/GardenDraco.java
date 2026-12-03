package nangorblast.ui.garden;

import com.jme3.anim.AnimComposer;
import com.jme3.asset.AssetManager;
import com.jme3.font.BitmapText;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.control.BillboardControl;
import com.jme3.scene.shape.Quad;
import com.jme3.scene.shape.Torus;

import nangorblast.core.GameSnapshot;

/** Menyambungkan pose Draco dengan fase serangan yang sedang tampil. */
final class GardenDraco {
    private static final ColorRGBA VULNERABLE = new ColorRGBA(.50f, 1, .64f, 1);
    private static final ColorRGBA PROTECTED = new ColorRGBA(1, .72f, .31f, 1);
    private final Node body;
    private final AnimComposer animation;
    private final Node badge = new Node("Status Draco");
    private final Geometry border;
    private final Geometry ring;
    private final BitmapText status;
    private String clip = "";
    private float age;
    private float lift;

    GardenDraco(AssetManager assets, Node actor, Node body) {
        this.body = body;
        animation = findAnimation(body);
        play("Flight");
        var billboard = new BillboardControl();
        billboard.setAlignment(BillboardControl.Alignment.Screen);
        badge.addControl(billboard);
        badge.setShadowMode(RenderQueue.ShadowMode.Off);
        border = marker(assets, "Garis status", new Quad(1.30f, .34f), PROTECTED);
        border.setLocalTranslation(-.65f, -.17f, 0);
        badge.attachChild(border);
        var background = marker(assets, "Latar status", new Quad(1.25f, .29f), GardenHud.INK);
        background.setLocalTranslation(-.625f, -.145f, .009f);
        badge.attachChild(background);
        status = new BitmapText(assets.loadFont(GardenHud.UI + "canopy.fnt"));
        badge.attachChild(status);
        actor.attachChild(badge);

        ring = marker(assets, "Lingkar sasaran Draco", new Torus(26, 8, .023f, .44f), VULNERABLE);
        ring.rotate(FastMath.HALF_PI, 0, 0);
        ring.setLocalTranslation(0, .037f, 0);
        ring.setShadowMode(RenderQueue.ShadowMode.Off);
        actor.attachChild(ring);
    }

    static ColorRGBA statusColor(boolean vulnerable) {
        return vulnerable ? VULNERABLE : PROTECTED;
    }

    void update(GameSnapshot.BossStatus boss, float tpf) {
        boolean vulnerable = boss.vulnerable();
        play(switch (boss.stage()) {
            case WARNING -> "Warning";
            case ATTACKING -> switch (boss.attack()) {
                case "Bite" -> "Bite";
                case "Fire Breath" -> "Breath";
                case "Wing Gust" -> "Gust";
                case "Swoop" -> "Swoop";
                default -> "Flight";
            };
            default -> vulnerable ? "Recover" : "Flight";
        });
        age += tpf;
        boolean quick = boss.phase() >= 2 && (clip.equals("Swoop") || clip.equals("Breath"));
        float speed = quick ? 2 : 1;
        boolean holdFinalPose = clip.equals("Warning") || clip.equals("Bite") || clip.equals("Breath")
                || clip.equals("Gust") || clip.equals("Swoop");
        double duration = animation.getAnimClip(clip).getLength();
        double tail = Math.max(0, duration - .04);
        boolean atEnd = holdFinalPose && age * speed >= tail;
        if (atEnd) {
            animation.setTime(tail);
        }
        animation.setGlobalSpeed(tpf == 0 || atEnd ? 0 : speed);
        float targetLift = vulnerable ? 0 : switch (clip) {
            case "Swoop" -> .45f;
            case "Bite", "Breath" -> .13f;
            default -> .29f + .07f * FastMath.sin(age * FastMath.TWO_PI);
        };
        lift += (targetLift - lift) * Math.min(1, tpf * 14);
        float lunge = clip.equals("Bite") ? .30f * FastMath.sin(FastMath.PI * Math.min(1, age * 2.8f)) : 0;
        body.setLocalTranslation(0, lift, lunge);
        badge.setLocalTranslation(0, 1.36f + lift, 0);
        String caption = vulnerable ? "RENTAN" : "KEBAL";
        if (!caption.equals(status.getText())) {
            ColorRGBA accent = statusColor(vulnerable);
            status.setColor(accent);
            GardenHud.fitLabel(status, caption, -.58f, -.13f, 1.16f, .26f, .31f, .018f);
            border.getMaterial().setColor("Color", accent);
        }
        ring.setCullHint(vulnerable ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
        ring.setLocalScale(1 + .08f * FastMath.sin(age * 11));
    }

    void fall() {
        play("Fall");
        body.setLocalTranslation(0, 0, 0);
        animation.setGlobalSpeed(1);
        badge.removeFromParent();
        ring.removeFromParent();
    }

    private static Geometry marker(AssetManager assets, String name, Mesh mesh, ColorRGBA color) {
        var geometry = new Geometry(name, mesh);
        var material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        material.setColor("Color", color);
        geometry.setMaterial(material);
        return geometry;
    }

    private void play(String action) {
        if (!action.equals(clip)) {
            clip = action;
            age = 0;
            animation.setCurrentAction(action);
        }
    }

    static AnimComposer findAnimation(Spatial body) {
        var found = new AnimComposer[1];
        body.depthFirstTraversal(spatial -> {
            var composer = spatial.getControl(AnimComposer.class);
            if (composer != null) {
                found[0] = composer;
            }
        });
        if (found[0] == null) {
            throw new IllegalStateException("Model Draco harus memiliki rig animasi");
        }
        return found[0];
    }
}
