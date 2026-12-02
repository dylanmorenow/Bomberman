package nangorblast.core;

import java.util.List;
import java.util.random.RandomGenerator;

import nangorblast.map.EntityFactory;
import nangorblast.map.GameMap;
import nangorblast.map.InvalidMapException;
import nangorblast.map.MapLoader;
import nangorblast.map.MapValidator;
import nangorblast.map.PowerUpSpawner;
import nangorblast.player.Player;

public final class GreenGardenSessionFactory implements SessionFactory {
    private final EntityFactory entities = new EntityFactory();
    private final MapLoader loader = new MapLoader(entities);
    private final MapValidator validator = new MapValidator();
    private final String mapPath;

    public GreenGardenSessionFactory(String mapPath) {
        this.mapPath = mapPath;
    }

    @Override
    public GameSession create() throws GameInitializationException {
        try {
            GameMap map = mapPath == null ? loader.loadDefault() : loader.load(mapPath);
            validator.validate(map);
            var remote = PowerUpSpawner.guaranteedRemote(map)
                    .orElseThrow(() -> new InvalidMapException("Tidak ada lantai untuk Remote Detonator"));
            PowerUpSpawner.assignCrateDrops(map, RandomGenerator.getDefault());
            var session = new GreenGardenSession(map, entities);
            session.world().addPowerUp(remote);
            return session;
        } catch (InvalidMapException failure) {
            throw new GameInitializationException(failure.getMessage(), failure);
        }
    }

    private static final class GreenGardenSession implements GameSession {
        private final GameWorldImplementation world;
        private int score;

        GreenGardenSession(GameMap map, EntityFactory entities) {
            var enemies = entities.createEnemies(map);
            world = new GameWorldImplementation(map, List.of(new Player(1, map.playerSpawn())),
                    enemies, points -> score += points);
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
        public void awardWinBonus(int secondsLeft) {
            world.addScore(100 * remainingLives() + 10 * secondsLeft);
        }

        @Override
        public int score() { return score; }
    }
}
