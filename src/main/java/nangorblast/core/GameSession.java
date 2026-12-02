package nangorblast.core;

/**
 * Sesi hasil inisialisasi modul produksi, bukan implementasi gameplay baru.
 * Semua metode selain world dipanggil di bawah lock dunia oleh engine.
 */
public interface GameSession {
    GameWorldImplementation world();

    /** Total nyawa pemain yang masih aktif; nol berarti tidak ada pemain hidup. */
    int remainingLives();

    /** True jika pemain yang masih hidup berada pada exit. */
    boolean hasReachedExit();

    /** Delegasikan ke ScoreManager; engine menjamin pemanggilan sekali pada WIN. */
    void awardWinBonus(int secondsLeft);
}
