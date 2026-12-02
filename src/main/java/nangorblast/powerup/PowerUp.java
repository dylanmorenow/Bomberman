package nangorblast.powerup;

import nangorblast.model.Entity;
import nangorblast.model.Position;
import nangorblast.player.Player;

/**
 * F06 - Item Power-Up di map. Muncul dari DestructibleBlock yang hancur, diambil dengan
 * cara player melangkah ke tilenya, lalu hilang. Enemy tidak bisa mengambilnya, karena
 * {@link #applyTo(Player)} hanya menerima Player.
 */
public class PowerUp extends Entity {
    private final PowerUpType type;

    public PowerUp(Position position, PowerUpType type) {
        super(position);
        this.type = type;
    }

    public PowerUpType getType() { return type; }

    /**
     * Terapkan efek ke player yang mengambilnya, lalu nonaktifkan power-up ini supaya
     * dibersihkan dari map (F06: hilang setelah diambil). Batas maksimum tiap efek
     * (kapasitas bom, jangkauan, kecepatan, nyawa) dijaga oleh Player, bukan di sini.
     * Efek tetap ada saat nyawa berkurang dan berlaku sampai game di-restart, karena
     * disimpan pada status Player. Jika power-up sudah terpakai, pemanggilan diabaikan
     * supaya dua pemain (co-op) tidak bisa mengambil item yang sama dua kali.
     */
    public void applyTo(Player player) {
        if (!active) {
            return;
        }
        switch (type) {
            case BOMB_UP -> player.increaseBombCapacity();
            case FIRE_UP -> player.increaseBlastRange();
            case SPEED_UP -> player.increaseSpeed();
            case REMOTE_DETONATOR -> player.unlockRemote();
            case HEART -> player.addLife();
        }
        deactivate();
    }

    @Override
    public char symbol() {
        return switch (type) {
            case BOMB_UP -> '+';
            case FIRE_UP -> 'f';
            case SPEED_UP -> 's';
            case REMOTE_DETONATOR -> 'r';
            case HEART -> 'h';
        };
    }
}
