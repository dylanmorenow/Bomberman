package nangorblast.powerup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import nangorblast.model.Position;
import nangorblast.player.Player;

class PowerUpTest {

    /** Test double: mencatat efek mana yang dipanggil. */
    private static class RecordingPlayer extends Player {
        final Map<PowerUpType, Integer> calls = new EnumMap<>(PowerUpType.class);

        RecordingPlayer() { super(new Position(1, 1)); }

        private void record(PowerUpType t) { calls.merge(t, 1, Integer::sum); }

        @Override public void increaseBombCapacity() { record(PowerUpType.BOMB_UP); }
        @Override public void increaseBlastRange() { record(PowerUpType.FIRE_UP); }
        @Override public void increaseSpeed() { record(PowerUpType.SPEED_UP); }
        @Override public void unlockRemote() { record(PowerUpType.REMOTE_DETONATOR); }
        @Override public void addLife() { record(PowerUpType.HEART); }
    }

    @Test
    void eachTypeCallsOnlyItsOwnEffectOnce() {
        for (PowerUpType type : PowerUpType.values()) {
            RecordingPlayer player = new RecordingPlayer();
            new PowerUp(new Position(2, 2), type).applyTo(player);
            assertEquals(Map.of(type, 1), player.calls, "tipe " + type);
        }
    }

    @Test
    void powerUpIsRemovedAfterPickup() {
        PowerUp powerUp = new PowerUp(new Position(2, 2), PowerUpType.HEART);
        assertTrue(powerUp.isActive());
        powerUp.applyTo(new RecordingPlayer());
        assertFalse(powerUp.isActive());
    }

    @Test
    void usedPowerUpCannotBePickedUpTwice() {
        PowerUp powerUp = new PowerUp(new Position(2, 2), PowerUpType.BOMB_UP);
        RecordingPlayer first = new RecordingPlayer();
        RecordingPlayer second = new RecordingPlayer();
        powerUp.applyTo(first);
        powerUp.applyTo(second);
        assertEquals(1, first.calls.get(PowerUpType.BOMB_UP));
        assertTrue(second.calls.isEmpty());
    }

    @Test
    void symbolsFollowLegend() {
        Position p = new Position(0, 0);
        assertEquals('+', new PowerUp(p, PowerUpType.BOMB_UP).symbol());
        assertEquals('f', new PowerUp(p, PowerUpType.FIRE_UP).symbol());
        assertEquals('s', new PowerUp(p, PowerUpType.SPEED_UP).symbol());
        assertEquals('r', new PowerUp(p, PowerUpType.REMOTE_DETONATOR).symbol());
        assertEquals('h', new PowerUp(p, PowerUpType.HEART).symbol());
    }
}
