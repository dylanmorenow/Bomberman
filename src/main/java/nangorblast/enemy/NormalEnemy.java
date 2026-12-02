package nangorblast.enemy;

import java.util.ArrayList;
import java.util.Set;

import nangorblast.map.MapGrid;
import nangorblast.model.DamageSource;
import nangorblast.model.Direction;
import nangorblast.model.GameWorld;
import nangorblast.model.Position;

public final class NormalEnemy extends Enemy {
    private final MovementStrategy movement;
    private double moveTimer = 0.6;

    public NormalEnemy(Position spawn, MapGrid map, boolean chaser, Set<Position> reserved) {
        super(spawn, 1, chaser ? 2.0 : 1.7, 100);
        var route = new ArrayList<Position>();
        route.add(spawn);
        // Tetapkan rute saat spawn dan hindari waypoint yang digunakan musuh lain.
        for (Direction direction : Direction.values()) {
            Position next = spawn.move(direction);
            if (map.isWalkable(next) && reserved.add(next)) {
                route.add(next);
                break;
            }
        }
        var patrol = new PatrolMovement(route);
        movement = chaser ? new ChaseMovement(patrol) : patrol;
    }

    @Override
    public void update(double dt, GameWorld world) {
        moveTimer -= dt;
        if (moveTimer > 0) {
            return;
        }
        moveTimer = 1 / speed;
        Direction next = movement.nextMove(this, world);
        if (next == null) {
            checkContactDamage(world);
            return;
        }
        setDirection(next);
        Position target = getPosition().move(next);
        for (var player : world.players()) {
            if (player.isAlive() && player.getPosition().equals(target)) {
                player.receiveHit(DamageSource.ENEMY_CONTACT, world);
                return;
            }
        }
        if (world.isFree(target, this)) {
            setPosition(target);
        }
    }

    @Override
    public char symbol() {
        return movement instanceof ChaseMovement ? 'C' : 'E';
    }
}
