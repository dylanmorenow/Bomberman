package nangorblast.core;

import java.util.List;
import java.util.stream.Stream;
import java.util.random.RandomGenerator;

import nangorblast.bomb.BombType;
import nangorblast.map.EntityFactory;
import nangorblast.map.GameMap;
import nangorblast.map.InvalidMapException;
import nangorblast.map.MapLoader;
import nangorblast.map.MapValidator;
import nangorblast.map.PowerUpSpawner;
import nangorblast.boss.Boss;
import nangorblast.model.Direction;
import nangorblast.model.Position;
import nangorblast.player.Player;
import nangorblast.powerup.PowerUp;
import nangorblast.powerup.PowerUpType;

public final class GreenGardenSessionFactory implements SessionFactory {
    private final EntityFactory entities = new EntityFactory();
    private final MapLoader loader = new MapLoader(entities);
    private final MapValidator validator = new MapValidator();
    private final String mapPath;
    private final PlayMode mode;

    public GreenGardenSessionFactory(String mapPath) {
        this(mapPath, PlayMode.SOLO);
    }

    public GreenGardenSessionFactory(String mapPath, PlayMode mode) {
        this.mapPath = mapPath;
        this.mode = mode;
    }

    @Override
    public GameSession create() throws GameInitializationException {
        try {
            if (mode == PlayMode.DRACO_PRACTICE && mapPath != null) {
                throw new InvalidMapException("Latihan Draco memakai layout Green Garden bawaan");
            }
            GameMap map = mapPath == null ? loader.loadDefault() : loader.load(mapPath);
            validator.validate(map);
            PowerUpSpawner.assignCrateDrops(map, RandomGenerator.getDefault());
            Player first = firstPlayer(map);
            var players = mode == PlayMode.COOP ? List.of(first, new Player(2, secondSpawn(map))) : List.of(first);
            var session = new GreenGardenSession(map, entities, players, mode);
            map.placedPowerUps().forEach((tile, type) -> session.world().addPowerUp(new PowerUp(tile, type)));
            if (!map.placedPowerUps().containsValue(PowerUpType.REMOTE_DETONATOR)) {
                PowerUpSpawner.guaranteedRemote(map).ifPresent(session.world()::addPowerUp);
            }
            return session;
        } catch (InvalidMapException failure) {
            throw new GameInitializationException(failure.getMessage(), failure);
        }
    }

    private Player firstPlayer(GameMap map) {
        if (mode != PlayMode.DRACO_PRACTICE) {
            return new Player(1, map.playerSpawn());
        }
        // Mulai dua tile di baris yang sama supaya Draco bisa langsung memberi telegraph.
        Position arenaSpawn = map.bossSpawn().move(Direction.LEFT).move(Direction.LEFT);
        var player = new Player(1, arenaSpawn);
        player.selectBombType(BombType.PUMPED);
        player.unlockRemote();
        return player;
    }

    private static Position secondSpawn(GameMap map) throws InvalidMapException {
        return Stream.of(Direction.RIGHT, Direction.DOWN, Direction.LEFT, Direction.UP)
                .map(map.playerSpawn()::move)
                .filter(map::isWalkable)
                .filter(tile -> !tile.equals(map.exit()) && !tile.equals(map.bossSpawn())
                        && !map.enemySpawns().contains(tile))
                .findFirst()
                .orElseThrow(() -> new InvalidMapException("Co-op memerlukan satu lantai kosong di samping spawn"));
    }

    private static final class GreenGardenSession implements GameSession {
        private final GameWorldImplementation world;
        private int score;

        GreenGardenSession(GameMap map, EntityFactory entities, List<Player> players, PlayMode mode) {
            var enemies = entities.createEnemies(map);
            if (mode == PlayMode.DRACO_PRACTICE) {
                enemies = enemies.stream().filter(Boss.class::isInstance).toList();
            }
            world = new GameWorldImplementation(map, players, enemies, points -> score += points);
            enemies.forEach(enemy -> enemy.addObserver(defeated -> world.addScore(defeated.getScoreValue())));
        }

        @Override
        public GameWorldImplementation world() { return world; }

        @Override
        public int remainingLives() {
            return world.players().stream().mapToInt(Player::getLives).sum();
        }

        @Override
        public boolean hasReachedExit() {
            return world.players().stream().anyMatch(player ->
                    player.isAlive() && player.getPosition().equals(world.map().exit()));
        }

        @Override
        public boolean exitUnlocked() {
            return world.players().size() == 1 ? GameSession.super.exitUnlocked()
                    : world.enemies().stream().noneMatch(Boss.class::isInstance);
        }

        @Override
        public void awardWinBonus(int secondsLeft) {
            world.addScore(100 * remainingLives() + 10 * secondsLeft);
        }

        @Override
        public int score() { return score; }
    }
}
