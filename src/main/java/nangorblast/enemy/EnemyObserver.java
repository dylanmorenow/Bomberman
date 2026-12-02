package nangorblast.enemy;

/** Observer saat enemy atau boss kalah, dipakai misalnya oleh ScoreManager (F08). */
public interface EnemyObserver {
    void onEnemyDefeated(Enemy enemy);
}
