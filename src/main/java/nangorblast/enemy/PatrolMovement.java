package nangorblast.enemy;

import java.util.List;

import nangorblast.map.Pathfinder;
import nangorblast.model.Direction;
import nangorblast.model.GameWorld;
import nangorblast.model.Position;

final class PatrolMovement implements MovementStrategy {
    private final List<Position> route;
    private int targetIndex;

    PatrolMovement(List<Position> route) {
        this.route = List.copyOf(route);
    }

    @Override
    public Direction nextMove(Enemy self, GameWorld world) {
        if (self.getPosition().equals(route.get(targetIndex))) {
            targetIndex = (targetIndex + 1) % route.size();
        }
        Position goal = route.get(targetIndex);
        return Pathfinder.firstStep(self.getPosition(), goal, tile ->
                world.map().isWalkable(tile) && (tile.equals(goal) || world.isFree(tile, self)))
                .orElse(null);
    }
}
