package nangorblast.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import nangorblast.bomb.BombType;
import nangorblast.model.Position;
import nangorblast.powerup.PowerUp;
import nangorblast.powerup.PowerUpType;

class BlockTest {
    private static final Position P = new Position(3, 4);

    @Test
    void indestructibleSurvivesEveryBomb() {
        Block block = new IndestructibleBlock(P);
        for (BombType type : BombType.values()) {
            assertFalse(block.hitBy(type), type.name());
        }
    }

    @Test
    void destructibleIsDestroyedByEveryBomb() {
        Block block = new DestructibleBlock(P);
        for (BombType type : BombType.values()) {
            assertTrue(block.hitBy(type), type.name());
        }
    }

    @Test
    void reinforcedIsDestroyedOnlyByPumped() {
        Block block = new ReinforcedBlock(P);
        assertTrue(block.hitBy(BombType.PUMPED));
        assertFalse(block.hitBy(BombType.NORMAL));
        assertFalse(block.hitBy(BombType.REMOTE));
    }

    @Test
    void everyBlockStopsExplosionAndKeepsPosition() {
        for (Block block : new Block[] {
                new IndestructibleBlock(P), new DestructibleBlock(P), new ReinforcedBlock(P)}) {
            assertTrue(block.blocksExplosion());
            assertEquals(P, block.position());
        }
    }

    @Test
    void nullPositionIsRejected() {
        assertThrows(NullPointerException.class, () -> new IndestructibleBlock(null));
        assertThrows(NullPointerException.class, () -> new DestructibleBlock(null));
        assertThrows(NullPointerException.class, () -> new ReinforcedBlock(null));
    }

    @Test
    void destructibleWithoutPowerUpDropsNothing() {
        DestructibleBlock block = new DestructibleBlock(P);
        assertTrue(block.getHiddenPowerUp().isEmpty());
        assertTrue(block.dropPowerUp().isEmpty());
    }

    @Test
    void powerUpCanBeAssignedAfterCreationAndDropsAtBlockPosition() {
        DestructibleBlock block = new DestructibleBlock(P);
        block.setHiddenPowerUp(PowerUpType.REMOTE_DETONATOR);
        assertEquals(PowerUpType.REMOTE_DETONATOR, block.getHiddenPowerUp().orElseThrow());

        PowerUp drop = block.dropPowerUp().orElseThrow();
        assertEquals(P, drop.getPosition());
        assertEquals(PowerUpType.REMOTE_DETONATOR, drop.getType());
    }

    @Test
    void eachDropIsANewPowerUpAndCanBeCleared() {
        DestructibleBlock block = new DestructibleBlock(P, PowerUpType.HEART);
        assertTrue(block.dropPowerUp().orElseThrow() != block.dropPowerUp().orElseThrow());
        block.setHiddenPowerUp(null);
        assertTrue(block.dropPowerUp().isEmpty());
    }
}
