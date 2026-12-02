package nangorblast.map;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

import nangorblast.model.Direction;
import nangorblast.model.Position;

/** BFS pada grid empat arah. Pemanggil menentukan tile yang boleh dilewati. */
public final class Pathfinder {
    private Pathfinder() { }

    public static Optional<Direction> firstStep(Position start, Position goal, Predicate<Position> passable) {
        if (start.equals(goal)) {
            return Optional.empty();
        }
        Map<Position, Direction> firstSteps = new HashMap<>();
        firstSteps.put(start, null);
        var queue = new ArrayDeque<Position>();
        queue.add(start);
        while (!queue.isEmpty()) {
            Position current = queue.remove();
            for (Direction direction : Direction.values()) {
                Position next = current.move(direction);
                if (firstSteps.containsKey(next) || !passable.test(next)) {
                    continue;
                }
                Direction first = current.equals(start) ? direction : firstSteps.get(current);
                if (next.equals(goal)) {
                    return Optional.of(first);
                }
                firstSteps.put(next, first);
                queue.add(next);
            }
        }
        return Optional.empty();
    }
}
