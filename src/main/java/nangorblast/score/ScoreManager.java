package nangorblast.score;

import nangorblast.enemy.Enemy;
import nangorblast.enemy.EnemyObserver;

/**
 * F08 - Skor satu sesi, dipakai bersama oleh semua pemain (co-op). Satu-satunya penyimpan
 * skor: GameWorld hanya meneruskan {@code addScore} ke {@link #add(int)}.
 *
 * <p>Kelas ini tidak melakukan sinkronisasi sendiri. Semua pemanggilan (observer, addScore,
 * pembacaan untuk snapshot) berjalan di bawah lock dunia milik GameWorldImplementation.
 */
public class ScoreManager implements EnemyObserver {
    /** Bonus per nyawa pemain yang tersisa saat menang. */
    public static final int LIFE_BONUS = 100;
    /** Bonus per detik waktu tersisa saat menang. */
    public static final int TIME_BONUS = 10;

    private int score;

    /** Tambah skor. Poin negatif ditolak, karena skor tidak boleh berkurang. */
    public void add(int points) {
        if (points < 0) {
            throw new IllegalArgumentException("Penambahan score tidak boleh negatif: " + points);
        }
        score += points;
    }

    public int getScore() {
        return score;
    }

    /** Mulai sesi baru: skor kembali ke nol. */
    public void reset() {
        score = 0;
    }

    /**
     * Bonus kemenangan: {@code lives * LIFE_BONUS + secondsLeft * TIME_BONUS}. Engine
     * memanggilnya sekali saat transisi ke WIN, dengan jumlah nyawa pemain yang masih aktif
     * dan detik tersisa yang ditampilkan. Pembatasan "hanya sekali" ada di engine.
     */
    public void applyWinBonus(int lives, int secondsLeft) {
        if (lives < 0 || secondsLeft < 0) {
            throw new IllegalArgumentException(
                    "Nyawa dan sisa waktu tidak boleh negatif: " + lives + ", " + secondsLeft);
        }
        add(lives * LIFE_BONUS + secondsLeft * TIME_BONUS);
    }

    /** Skor kekalahan enemy hanya masuk lewat sini; GameWorld.addScore tidak dipanggil lagi. */
    @Override
    public void onEnemyDefeated(Enemy enemy) {
        add(enemy.getScoreValue());
    }
}
