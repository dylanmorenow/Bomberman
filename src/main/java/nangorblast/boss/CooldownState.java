package nangorblast.boss;

import nangorblast.model.GameWorld;

final class CooldownState implements BossBehaviorState {
    static final CooldownState INSTANCE = new CooldownState();

    private CooldownState() {
    }

    @Override
    public BossState kind() {
        return BossState.COOLDOWN;
    }

    @Override
    public void update(Boss boss, double dt, GameWorld world) {
        boss.tickVulnerability(dt);
        if (boss.consumeStateTimer(dt)) {
            boss.beginNextAttack(world);
        }
    }
}
