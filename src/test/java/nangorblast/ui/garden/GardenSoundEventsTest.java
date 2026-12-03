package nangorblast.ui.garden;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import nangorblast.boss.BossState;
import nangorblast.core.GameSnapshot;
import nangorblast.model.GameState;
import nangorblast.model.Position;
import nangorblast.ui.garden.GardenSoundEvents.Cue;

class GardenSoundEventsTest {
    @Test
    void explosionPlaysOnceEvenWhenAnEarlierBlastStillCoversTheTile() {
        var before = frame(BossState.COOLDOWN, "", 2);
        var after = frame(BossState.COOLDOWN, "", 3);
        assertEquals(Set.of(Cue.BLAST), GardenSoundEvents.between(before, after));
        assertTrue(GardenSoundEvents.between(after, after).isEmpty());
    }

    @Test
    void dracoUsesSeparateCuesForTelegraphAndEveryAttack() {
        var idle = frame(BossState.COOLDOWN, "", 0);
        var attacks = Map.of("Fire Breath", Cue.BREATH, "Swoop", Cue.SWOOP,
                "Wing Gust", Cue.GUST, "Bite", Cue.BITE);
        attacks.forEach((attack, cue) -> {
            var warning = frame(BossState.WARNING, attack, 0);
            var active = frame(BossState.ATTACKING, attack, 0);
            assertEquals(Set.of(Cue.WARNING), GardenSoundEvents.between(idle, warning));
            assertEquals(Set.of(cue), GardenSoundEvents.between(warning, active));
            assertTrue(GardenSoundEvents.between(active, active).isEmpty());
        });
    }

    private static GameSnapshot frame(BossState stage, String attack, long detonations) {
        return new GameSnapshot(GameState.PLAYING, 150, 0, 14, 10, Map.of(), new Position(12, 1), false,
                List.of(), List.of(), 6, new GameSnapshot.BossStatus(8, 8, 1, false, stage, attack, 0), detonations);
    }
}
