package nangorblast.enemy;

import java.util.Comparator;

import nangorblast.map.Pathfinder;
import nangorblast.model.Direction;
import nangorblast.model.GameWorld;
import nangorblast.model.Position;
import nangorblast.player.Player;

final class ChaseMovement implements MovementStrategy {
    private static final int DETECTION_RANGE = 3;
    private final MovementStrategy patrol;

    ChaseMovement(MovementStrategy patrol) {
        this.patrol = patrol;
    }

    @Override
    public Direction nextMove(Enemy self, GameWorld world) {
        Position from = self.getPosition();
        var target = world.players().stream()
                .filter(Player::isAlive)
                .map(Player::getPosition)
                .filter(tile -> from.distanceTo(tile) <= DETECTION_RANGE)
                .min(Comparator.comparingInt(from::distanceTo));
        if (target.isEmpty()) {
            return patrol.nextMove(self, world);
        }
        Position goal = target.get();
        return Pathfinder.firstStep(from, goal, tile -> tile.equals(goal) || world.isFree(tile, self)).orElse(null);
    }
}
