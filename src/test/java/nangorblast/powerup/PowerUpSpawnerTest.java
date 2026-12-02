package nangorblast.powerup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

import org.junit.jupiter.api.Test;

import nangorblast.block.DestructibleBlock;
import nangorblast.model.Position;

class PowerUpSpawnerTest {

    @Test
    void dropChanceIsThirtyPercent() {
        assertEquals(0.3, PowerUpSpawner.DROP_CHANCE);
    }

    @Test
    void dropRateIsAboutThirtyPercentAndAllTypesAppear() {
        PowerUpSpawner spawner = new PowerUpSpawner(new Random(42));
        int rolls = 20_000;
        int drops = 0;
        Map<PowerUpType, Integer> perType = new EnumMap<>(PowerUpType.class);
        for (int i = 0; i < rolls; i++) {
            Optional<PowerUpType> drop = spawner.rollDrop();
            if (drop.isPresent()) {
                drops++;
                perType.merge(drop.get(), 1, Integer::sum);
            }
        }
        double rate = (double) drops / rolls;
        assertTrue(rate > 0.28 && rate < 0.32, "rate = " + rate);
        assertEquals(PowerUpType.values().length, perType.size());
        // tiap jenis kira-kira 1/5 dari seluruh drop
        for (int count : perType.values()) {
            double share = (double) count / drops;
            assertTrue(share > 0.17 && share < 0.23, "share = " + share);
        }
    }

    @Test
    void rollDropIsDeterministicForSameSeed() {
        PowerUpSpawner a = new PowerUpSpawner(new Random(7));
        PowerUpSpawner b = new PowerUpSpawner(new Random(7));
        for (int i = 0; i < 100; i++) {
            assertEquals(a.rollDrop(), b.rollDrop());
        }
    }

    private static List<DestructibleBlock> blocks(int n) {
        List<DestructibleBlock> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            list.add(new DestructibleBlock(new Position(i, 0)));
        }
        return list;
    }

    private static long remoteCount(List<DestructibleBlock> blocks) {
        return blocks.stream()
                .filter(b -> b.getHiddenPowerUp().filter(t -> t == PowerUpType.REMOTE_DETONATOR).isPresent())
                .count();
    }

    @Test
    void guaranteedRemoteIsPlacedInExactlyOneBlock() {
        for (long seed = 0; seed < 50; seed++) {
            List<DestructibleBlock> list = blocks(10);
            new PowerUpSpawner(new Random(seed)).assignGuaranteedRemote(list);
            assertEquals(1, remoteCount(list), "seed " + seed);
        }
    }

    @Test
    void guaranteedRemoteWorksWithSingleBlock() {
        List<DestructibleBlock> list = blocks(1);
        new PowerUpSpawner().assignGuaranteedRemote(list);
        assertEquals(1, remoteCount(list));
    }

    @Test
    void guaranteedRemoteIsNotDuplicatedWhenAlreadyPresent() {
        List<DestructibleBlock> list = blocks(5);
        list.get(3).setHiddenPowerUp(PowerUpType.REMOTE_DETONATOR);
        new PowerUpSpawner(new Random(1)).assignGuaranteedRemote(list);
        assertEquals(1, remoteCount(list));
        assertTrue(list.get(3).getHiddenPowerUp().isPresent());
    }

    @Test
    void guaranteedRemoteDoesNotTouchEmptyList() {
        new PowerUpSpawner().assignGuaranteedRemote(List.of()); // tidak boleh melempar
    }

    @Test
    void assignedBlockDropsRemoteAtItsOwnPosition() {
        List<DestructibleBlock> list = blocks(4);
        new PowerUpSpawner(new Random(3)).assignGuaranteedRemote(list);
        DestructibleBlock holder = list.stream().filter(b -> b.getHiddenPowerUp().isPresent()).findFirst().orElseThrow();
        PowerUp drop = holder.dropPowerUp().orElseThrow();
        assertEquals(PowerUpType.REMOTE_DETONATOR, drop.getType());
        assertEquals(holder.position(), drop.getPosition());
        assertFalse(list.stream().filter(b -> b != holder).anyMatch(b -> b.dropPowerUp().isPresent()));
    }
}
