package nangorblast.boss;

import nangorblast.model.GameWorld;

final class AttackingState implements BossBehaviorState {
    static final AttackingState INSTANCE = new AttackingState();

    private AttackingState() {
    }

    @Override
    public BossState kind() {
        return BossState.ATTACKING;
    }

    @Override
    public void update(Boss boss, double dt, GameWorld world) {
        boss.tickCurrentAttack(dt, world);
        if (boss.consumeStateTimer(dt)) {
            boss.finishAttack();
        }
    }
}
