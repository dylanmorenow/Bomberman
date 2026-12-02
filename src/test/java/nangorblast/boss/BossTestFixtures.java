package nangorblast.boss;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

import nangorblast.block.Block;
import nangorblast.block.IndestructibleBlock;
import nangorblast.bomb.Bomb;
import nangorblast.bomb.BombType;
import nangorblast.enemy.Enemy;
import nangorblast.explosion.Explosion;
import nangorblast.map.MapGrid;
import nangorblast.map.Tile;
import nangorblast.map.TileType;
import nangorblast.model.DamageSource;
import nangorblast.model.Damageable;
import nangorblast.model.Entity;
import nangorblast.model.GameWorld;
import nangorblast.model.Position;
import nangorblast.player.Player;
import nangorblast.powerup.PowerUp;

/** Helper test double khusus unit test modul boss. */
final class BossTestFixtures {

    private BossTestFixtures() {}

    static StubMapGrid openMap(int width, int height) {
        return new StubMapGrid(width, height);
    }

    static final class StubMapGrid implements MapGrid {
        private final int width;
        private final int height;
        private final Map<Position, Block> blocks = new HashMap<>();

        StubMapGrid(int width, int height) {
            this.width = width;
            this.height = height;
        }

        StubMapGrid addBlock(int x, int y) {
            Position p = new Position(x, y);
            blocks.put(p, new IndestructibleBlock(p));
            return this;
        }

        @Override public int width() { return width; }
        @Override public int height() { return height; }

        @Override
        public boolean isWalkable(Position p) {
            return p.x() >= 0 && p.x() < width && p.y() >= 0 && p.y() < height && !blocks.containsKey(p);
        }

        @Override public Optional<Block> blockAt(Position p) { return Optional.ofNullable(blocks.get(p)); }
        @Override public Tile cellAt(Position p) { return new Tile(TileType.FLOOR, blocks.get(p)); }
        @Override public void removeBlock(Position p) { blocks.remove(p); }
        @Override public Set<Position> bossArea() { return Set.of(); }
        @Override public Position playerSpawn() { return new Position(1, 1); }
        @Override public List<Position> enemySpawns() { return List.of(); }
        @Override public Position bossSpawn() { return new Position(5, 5); }
        @Override public Position exit() { return new Position(width - 1, height - 1); }
    }

    static final class DamageablePlayer extends Player implements Damageable {
        private final List<DamageSource> sources = new ArrayList<>();
        private int totalDamage;

        DamageablePlayer(Position spawn) {
            super(1, spawn);
        }

        int getTotalDamage() { return totalDamage; }
        List<DamageSource> getSources() { return List.copyOf(sources); }

        @Override
        public boolean takeDamage(int amount, DamageSource source) {
            if (!isActive() || amount <= 0) {
                return false;
            }
            totalDamage += amount;
            sources.add(source);
            return true;
        }
    }

    static final class StubBomb extends Bomb {
        StubBomb(Position position) { super(position, null, 1); }
        @Override public BombType type() { return BombType.NORMAL; }
        @Override public int bossDamage() { return 1; }
        @Override public boolean canDestroyReinforced() { return false; }
        @Override public char symbol() { return 'o'; }
    }

    static final class StubEnemy extends Enemy {
        StubEnemy(Position position) { super(position, 1, 1.0, 100); }
        @Override public char symbol() { return 'E'; }
        @Override public void update(double dtSeconds, GameWorld world) {}
    }

    static final class StubGameWorld implements GameWorld {
        private final MapGrid map;
        private final List<Player> players = new ArrayList<>();
        private final List<Enemy> enemies = new ArrayList<>();
        private final List<Bomb> bombs = new ArrayList<>();
        private final List<Explosion> explosions = new ArrayList<>();
        private final List<PowerUp> powerUps = new ArrayList<>();
        private int score;

        StubGameWorld(MapGrid map, Player... initialPlayers) {
            this.map = map;
            this.players.addAll(List.of(initialPlayers));
        }

        StubGameWorld addEnemy(Enemy enemy) {
            enemies.add(enemy);
            return this;
        }

        @Override public MapGrid map() { return map; }
        @Override public List<Player> players() { return List.copyOf(players); }
        @Override public List<Enemy> enemies() { return List.copyOf(enemies); }
        @Override public List<Bomb> bombs() { return List.copyOf(bombs); }
        @Override public List<Explosion> explosions() { return List.copyOf(explosions); }
        @Override public List<PowerUp> powerUps() { return List.copyOf(powerUps); }
        @Override public void addBomb(Bomb bomb) { bombs.add(bomb); }
        @Override public void addExplosion(Explosion explosion) { explosions.add(explosion); }
        @Override public void addPowerUp(PowerUp powerUp) { powerUps.add(powerUp); }
        @Override public void addScore(int points) { score += points; }

        @Override
        public boolean isFree(Position p, Entity mover) {
            if (!map.isWalkable(p)) return false;
            return players.stream().noneMatch(e -> e != mover && e.isActive() && e.getPosition().equals(p))
                    && enemies.stream().noneMatch(e -> e != mover && e.isActive() && e.getPosition().equals(p))
                    && bombs.stream().noneMatch(e -> e != mover && e.isActive() && e.getPosition().equals(p));
        }
    }

    static final class FixedRandom extends Random {
        private final int[] seq;
        private int idx;

        FixedRandom(int... seq) {
            this.seq = seq.length == 0 ? new int[] { 0 } : seq;
        }

        @Override
        public int nextInt(int bound) {
            int val = seq[idx++ % seq.length];
            return Math.floorMod(val, bound);
        }
    }
}
