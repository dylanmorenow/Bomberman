package nangorblast.ui.garden;

import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

import nangorblast.boss.BossState;
import nangorblast.core.GameSnapshot;
import nangorblast.model.GameState;
import nangorblast.model.Position;

/** Memetakan perubahan snapshot ke suara sekali putar, tanpa memengaruhi simulasi. */
final class GardenSoundEvents {
    enum Cue {
        STEP("step"), STEP_ALT("step-alt"), PLACE("place"), KICK("kick"), BLAST("blast"),
        PICKUP("pickup"), DAMAGE("damage"), WARNING("warning"), BITE("bite"), BREATH("breath"),
        GUST("gust"), SWOOP("swoop"), EXIT("exit"), VICTORY("victory"), DEFEAT("defeat");

        final String file;
        Cue(String file) { this.file = file; }
    }

    private GardenSoundEvents() { }

    static EnumSet<Cue> between(GameSnapshot previous, GameSnapshot frame) {
        var events = EnumSet.noneOf(Cue.class);
        if (previous == null || previous.state() != GameState.PLAYING
                || (frame.state() != GameState.PLAYING && frame.state() != GameState.WIN && frame.state() != GameState.LOSE)
                || frame.seconds() > previous.seconds()) {
            return events;
        }
        if (frame.detonationCount() > previous.detonationCount()) {
            events.add(Cue.BLAST);
        }
        if (frame.exitUnlocked() && !previous.exitUnlocked()) {
            events.add(Cue.EXIT);
        }
        if (frame.state() == GameState.WIN) {
            events.add(Cue.VICTORY);
        } else if (frame.state() == GameState.LOSE) {
            events.add(Cue.DEFEAT);
        }
        var boss = frame.boss();
        if (boss != null && previous.boss() != null && boss.stage() != previous.boss().stage()) {
            if (boss.stage() == BossState.WARNING) {
                events.add(Cue.WARNING);
            } else if (boss.stage() == BossState.ATTACKING) {
                events.add(switch (boss.attack()) {
                    case "Bite" -> Cue.BITE;
                    case "Fire Breath" -> Cue.BREATH;
                    case "Wing Gust" -> Cue.GUST;
                    case "Swoop" -> Cue.SWOOP;
                    default -> Cue.WARNING;
                });
            }
        }
        for (int i = 0; i < frame.players().size() && i < previous.players().size(); i++) {
            playerEvents(previous, frame, i, events);
        }
        if (startedRolling(previous, frame)) {
            events.add(Cue.KICK);
        }
        return events;
    }

    private static boolean startedRolling(GameSnapshot previous, GameSnapshot frame) {
        for (var sprite : frame.sprites()) {
            var bomb = sprite.bomb();
            if (bomb != null && bomb.kickDirection() != null && previous.sprites().stream().anyMatch(
                    old -> old.bomb() != null && old.bomb().id() == bomb.id() && old.bomb().kickDirection() == null)) {
                return true;
            }
        }
        return false;
    }

    private static void playerEvents(GameSnapshot previous, GameSnapshot frame, int index, Set<Cue> events) {
        var oldPlayer = previous.players().get(index);
        var player = frame.players().get(index);
        if (player.activeBombs() > oldPlayer.activeBombs()) {
            events.add(Cue.PLACE);
        }
        if (player.lives() < oldPlayer.lives()) {
            events.add(Cue.DAMAGE);
            return;
        }
        char avatar = index == 0 ? 'P' : '2';
        Position oldTile = playerTile(previous, avatar);
        Position tile = playerTile(frame, avatar);
        if (oldTile != null && tile != null && oldTile.distanceTo(tile) == 1) {
            events.add(Cue.STEP);
            if (tiles(previous, "+fsrh").contains(tile) && !tiles(frame, "+fsrh").contains(tile)) {
                events.add(Cue.PICKUP);
            }
        }
    }

    private static Position playerTile(GameSnapshot frame, char avatar) {
        for (var sprite : frame.sprites()) {
            if (sprite.symbol() == avatar) {
                return sprite.position();
            }
        }
        return null;
    }

    private static Set<Position> tiles(GameSnapshot frame, String symbols) {
        return frame.sprites().stream().filter(sprite -> symbols.indexOf(sprite.symbol()) >= 0)
                .map(GameSnapshot.Sprite::position).collect(Collectors.toSet());
    }
}
