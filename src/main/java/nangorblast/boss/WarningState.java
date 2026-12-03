package nangorblast.boss;

import nangorblast.model.GameWorld;

final class WarningState implements BossBehaviorState {
    static final WarningState INSTANCE = new WarningState();

    private WarningState() {
    }

    @Override
    public BossState kind() {
        return BossState.WARNING;
    }

    @Override
    public void update(Boss boss, double dt, GameWorld world) {
        if (boss.consumeStateTimer(dt)) {
            boss.startLockedAttack(world);
        }
    }
}
