package nangorblast.ui.garden;

import com.jme3.anim.AnimComposer;
import com.jme3.math.FastMath;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;

import nangorblast.core.GameSnapshot;

/** Menyambungkan pose Draco dengan fase serangan yang sedang tampil. */
final class GardenDraco {
    private final Node body;
    private final AnimComposer animation;
    private String clip = "";
    private float age;

    GardenDraco(Node body) {
        this.body = body;
        animation = findAnimation(body);
        play("Idle");
    }

    void update(GameSnapshot.BossStatus boss, float tpf) {
        play(switch (boss.stage()) {
            case WARNING -> "Warning";
            case ATTACKING -> switch (boss.attack()) {
                case "Bite" -> "Bite";
                case "Fire Breath" -> "Breath";
                case "Wing Gust" -> "Gust";
                case "Swoop" -> "Swoop";
                default -> "Idle";
            };
            default -> boss.vulnerable() ? "Recover" : "Idle";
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
        float lift = clip.equals("Swoop") ? .30f * Math.min(1, age * 7) : 0;
        float lunge = clip.equals("Bite") ? .30f * FastMath.sin(FastMath.PI * Math.min(1, age * 2.8f)) : 0;
        body.setLocalTranslation(0, lift, lunge);
    }

    void fall() {
        play("Fall");
        body.setLocalTranslation(0, 0, 0);
        animation.setGlobalSpeed(1);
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
