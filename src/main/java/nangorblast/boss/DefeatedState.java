package nangorblast.boss;

import nangorblast.model.GameWorld;

final class DefeatedState implements BossBehaviorState {
    static final DefeatedState INSTANCE = new DefeatedState();

    private DefeatedState() {
    }

    @Override
    public BossState kind() {
        return BossState.DEFEATED;
    }

    @Override
    public void update(Boss boss, double dt, GameWorld world) {
    }
}
