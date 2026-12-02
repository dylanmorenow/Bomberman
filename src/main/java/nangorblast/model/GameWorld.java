package nangorblast.model;

import java.util.List;

import nangorblast.bomb.Bomb;
import nangorblast.enemy.Enemy;
import nangorblast.explosion.Explosion;
import nangorblast.map.MapGrid;
import nangorblast.player.Player;
import nangorblast.powerup.PowerUp;

/**
 * KONTRAK BERSAMA. Pintu akses semua modul ke kondisi permainan.
 * Implementasi (dengan lock) dibuat Dylan. Perubahan interface ini harus disetujui berempat.
 */
public interface GameWorld {
    MapGrid map();

    /** Daftar player: 1 untuk single player, 2 untuk co-op (B04). */
    List<Player> players();
    List<Enemy> enemies();
    List<Bomb> bombs();
    List<Explosion> explosions();
    List<PowerUp> powerUps();

    void addBomb(Bomb bomb);
    void addExplosion(Explosion explosion);
    void addPowerUp(PowerUp powerUp);
    void addScore(int points);

    /** true jika tile bisa dimasuki mover: tidak ada block, bomb aktif, enemy, atau batas map. */
    boolean isFree(Position position, Entity mover);
}
