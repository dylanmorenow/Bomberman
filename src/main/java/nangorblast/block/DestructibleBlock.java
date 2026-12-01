package nangorblast.block;

import java.util.Optional;

import nangorblast.bomb.BombType;
import nangorblast.model.Position;
import nangorblast.powerup.PowerUp;
import nangorblast.powerup.PowerUpType;

/**
 * F04.2.2 - Block yang hancur oleh semua jenis Explosion. Boleh menyimpan jenis Power-Up
 * yang muncul setelah block hancur. Jenis disimpan (bukan objek PowerUp) supaya bisa diisi
 * setelah map dimuat, mis. oleh {@code PowerUpSpawner.assignGuaranteedRemote}, dan supaya
 * posisi power-up pasti sama dengan posisi block.
 *
 * <p>Saat {@link #hitBy(BombType)} mengembalikan true, pemanggil mengambil drop lewat
 * {@link #dropPowerUp()}.
 */
public class DestructibleBlock extends Block {
    private PowerUpType hiddenPowerUp; // null = tidak menyimpan power-up

    public DestructibleBlock(Position position) {
        this(position, null);
    }

    public DestructibleBlock(Position position, PowerUpType hiddenPowerUp) {
        super(position);
        this.hiddenPowerUp = hiddenPowerUp;
    }

    public Optional<PowerUpType> getHiddenPowerUp() {
        return Optional.ofNullable(hiddenPowerUp);
    }

    /** Isi atau ganti power-up tersembunyi; {@code null} untuk menghapusnya. */
    public void setHiddenPowerUp(PowerUpType type) {
        this.hiddenPowerUp = type;
    }

    /** Buat PowerUp baru di posisi block ini, atau kosong jika block tidak menyimpan power-up. */
    public Optional<PowerUp> dropPowerUp() {
        return getHiddenPowerUp().map(type -> new PowerUp(position(), type));
    }

    @Override
    public boolean hitBy(BombType type) {
        active = false;
        return true;
    }

    @Override
    public char symbol() {
        return 'D';
    }
}
