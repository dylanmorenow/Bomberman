package nangorblast.powerup;

import java.util.List;
import java.util.Optional;
import java.util.Random;

import nangorblast.block.DestructibleBlock;

/**
 * F06 - Aturan kemunculan Power-Up. Hanya menentukan JENIS yang muncul; objek PowerUp
 * dibuat dari posisi block lewat {@code DestructibleBlock.dropPowerUp()}.
 *
 * <p>Alur saat block hancur (dipanggil GameWorld.onBlockDestroyed): jika block sudah
 * menyimpan power-up (mis. Remote Detonator yang dijamin), pakai itu; jika tidak, panggil
 * {@link #rollDrop()}.
 */
public class PowerUpSpawner {
    /** F06: peluang 30% sebuah block hancur menjatuhkan power-up. */
    public static final double DROP_CHANCE = 0.3;

    private final Random random;

    public PowerUpSpawner() {
        this(new Random());
    }

    /** Random disuntik supaya hasil bisa diuji dengan seed tetap. */
    public PowerUpSpawner(Random random) {
        this.random = random;
    }

    /**
     * Undi satu block yang hancur: dengan peluang {@link #DROP_CHANCE} mengembalikan tepat
     * satu jenis acak (kelima jenis sama peluangnya), selain itu kosong.
     */
    public Optional<PowerUpType> rollDrop() {
        if (random.nextDouble() >= DROP_CHANCE) {
            return Optional.empty();
        }
        PowerUpType[] types = PowerUpType.values();
        return Optional.of(types[random.nextInt(types.length)]);
    }

    /**
     * F06: setiap map minimal punya satu Remote Detonator. Dipanggil sekali setelah map
     * dimuat. Jika sudah ada block yang menyimpan Remote Detonator, tidak berubah. Jika
     * daftar kosong (map tanpa block D) tidak ada yang bisa diisi, jadi tidak terjadi apa-apa.
     */
    public void assignGuaranteedRemote(List<DestructibleBlock> blocks) {
        if (blocks.isEmpty()) {
            return;
        }
        boolean alreadyHas = blocks.stream()
                .anyMatch(b -> b.getHiddenPowerUp().filter(t -> t == PowerUpType.REMOTE_DETONATOR).isPresent());
        if (alreadyHas) {
            return;
        }
        blocks.get(random.nextInt(blocks.size())).setHiddenPowerUp(PowerUpType.REMOTE_DETONATOR);
    }
}
