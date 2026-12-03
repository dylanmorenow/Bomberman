package nangorblast.boss;

import nangorblast.model.GameWorld;

/** State pattern untuk siklus perilaku Boss (F05.3.1). */
interface BossBehaviorState {
    BossState kind();

    void update(Boss boss, double dt, GameWorld world);
}
