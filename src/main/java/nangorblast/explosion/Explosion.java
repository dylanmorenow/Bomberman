package nangorblast.explosion;

import java.util.HashSet;
import java.util.Set;

import nangorblast.block.Block;
import nangorblast.block.DestructibleBlock;
import nangorblast.bomb.Bomb;
import nangorblast.boss.Boss;
import nangorblast.enemy.Enemy;
import nangorblast.model.DamageSource;
import nangorblast.model.Direction;
import nangorblast.model.Entity;
import nangorblast.model.GameWorld;
import nangorblast.model.Position;
import nangorblast.model.Updatable;
import nangorblast.player.Player;

public class Explosion extends Entity implements Updatable {
    private static final double DURATION_SECONDS = 0.5;
    private final Bomb source;
    private final Set<Entity> hit = new HashSet<>();
    private Set<Position> tiles;
    private double remaining = DURATION_SECONDS;

    public Explosion(Position center, Bomb source) {
        super(center);
        this.source = source;
    }

    public Set<Position> tiles() {
        return tiles == null ? Set.of() : tiles;
    }

    @Override
    public void update(double dt, GameWorld world) {
        if (tiles == null) {
            // Ledakan yang baru tercipta mendapat durasi utuh, termasuk hasil chain reaction.
            tiles = spread(world);
        } else {
            remaining -= dt;
            if (remaining <= 0) {
                deactivate();
                return;
            }
        }
        for (Player player : world.players()) {
            if (player.isAlive() && tiles.contains(player.getPosition()) && hit.add(player)) {
                player.receiveHit(DamageSource.EXPLOSION, world);
            }
        }
        for (Enemy enemy : world.enemies()) {
            if (enemy.isAlive() && tiles.contains(enemy.getPosition()) && !hit.contains(enemy)) {
                int damage = enemy instanceof Boss ? source.bossDamage() : 1;
                if (enemy.takeDamage(damage, DamageSource.EXPLOSION)) {
                    hit.add(enemy);
                }
            }
        }
        for (Bomb bomb : world.bombs()) {
            if (bomb.isActive() && tiles.contains(bomb.getPosition())) {
                bomb.detonate(world);
            }
        }
    }

    private Set<Position> spread(GameWorld world) {
        Set<Position> area = new HashSet<>();
        area.add(getPosition());
        for (Direction direction : Direction.values()) {
            Position tile = getPosition();
            for (int step = 0; step < source.getBlastRange(); step++) {
                tile = tile.move(direction);
                if (!world.map().inBounds(tile)) {
                    break;
                }
                Block block = world.map().blockAt(tile).orElse(null);
                if (block != null && block.blocksExplosion()) {
                    if (block.hitBy(source.type())) {
                        world.map().removeBlock(tile);
                        if (block instanceof DestructibleBlock crate) {
                            crate.dropPowerUp().ifPresent(world::addPowerUp);
                        }
                    }
                    break;
                }
                area.add(tile);
            }
        }
        return Set.copyOf(area);
    }

    @Override
    public char symbol() {
        return '*';
    }
}
