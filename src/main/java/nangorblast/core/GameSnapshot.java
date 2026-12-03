package nangorblast.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import nangorblast.block.Block;
import nangorblast.bomb.BombType;
import nangorblast.boss.Boss;
import nangorblast.boss.BossState;
import nangorblast.boss.WingGustAttack;
import nangorblast.model.Direction;
import nangorblast.model.Entity;
import nangorblast.model.GameState;
import nangorblast.model.Position;

/** Salinan satu frame untuk renderer. Diambil hanya ketika lock engine dan world dipegang. */
public record GameSnapshot(GameState state, int seconds, int score, int width, int height,
                           Map<Position, Character> blocks, Position exit, boolean exitUnlocked,
                           List<Sprite> sprites, List<PlayerStatus> players, int enemiesLeft,
                           BossStatus boss, long detonationCount) {
    public record Sprite(Position position, char symbol, Direction direction, Position enemySpawn, BombVisual bomb) {
        public Sprite(Position position, char symbol, Direction direction) {
            this(position, symbol, direction, null, null);
        }
    }
    public record BombVisual(long id, float fuseSeconds, Direction kickDirection) { }
    public record PlayerStatus(int lives, int bombCapacity, int activeBombs, int blastRange,
                               BombType selectedBomb, boolean remoteUnlocked, boolean invulnerable) { }
    public record BossStatus(int health, int maxHealth, int phase, boolean vulnerable, BossState stage,
                             String attack, int vulnerableTenths) { }

    static GameSnapshot empty(GameState state, int seconds) {
        return new GameSnapshot(state, seconds, 0, 0, 0, Map.of(), null, false, List.of(), List.of(), 0, null, 0);
    }

    static GameSnapshot capture(GameState state, int seconds, GameSession session) {
        var world = session.world();
        var map = world.map();
        var blocks = new HashMap<Position, Character>();
        for (int y = 0; y < map.height(); y++) {
            for (int x = 0; x < map.width(); x++) {
                var tile = new Position(x, y);
                map.blockAt(tile).map(Block::symbol).ifPresent(symbol -> blocks.put(tile, symbol));
            }
        }
        var sprites = new ArrayList<Sprite>();
        world.powerUps().forEach(item -> add(sprites, item, null));
        for (var bomb : world.bombs()) {
            if (bomb.isActive()) {
                var visual = new BombVisual(bomb.getId(), (float) bomb.getFuseSeconds(), bomb.getKickDirection());
                sprites.add(new Sprite(bomb.getPosition(), bomb.symbol(), null, null, visual));
            }
        }
        BossStatus bossStatus = null;
        for (var enemy : world.enemies()) {
            if (enemy instanceof Boss boss) {
                boss.getWarningTiles().forEach(tile -> sprites.add(new Sprite(tile, '!', null)));
                char symbol = boss.getCurrentPattern() instanceof WingGustAttack ? '~' : '^';
                boss.getActiveTiles().forEach(tile -> sprites.add(new Sprite(tile, symbol, null)));
                var attack = boss.getCurrentPattern();
                bossStatus = new BossStatus(boss.getHealth(), boss.getMaxHealth(), boss.getCurrentPhase(),
                        boss.isVulnerable(), boss.getBossState(), attack == null ? "" : attack.toString(),
                        (int) Math.ceil(boss.getVulnerableSeconds() * 10));
            }
            if (enemy.isActive()) {
                sprites.add(new Sprite(enemy.getPosition(), enemy.symbol(), enemy.getDirection(),
                        enemy.getSpawnPosition(), null));
            }
        }
        world.explosions().forEach(explosion ->
                explosion.tiles().forEach(tile -> sprites.add(new Sprite(tile, '*', null))));
        var players = new ArrayList<PlayerStatus>();
        for (var player : world.players()) {
            add(sprites, player, player.getDirection());
            players.add(new PlayerStatus(player.getLives(), player.getBombCapacity(), player.getActiveBombs(),
                    player.getBlastRange(), player.getSelectedBomb(), player.isRemoteUnlocked(),
                    player.isInvulnerable()));
        }
        return new GameSnapshot(state, seconds, session.score(), map.width(), map.height(),
                Map.copyOf(blocks), map.exit(), session.exitUnlocked(), List.copyOf(sprites),
                List.copyOf(players), world.enemies().size(), bossStatus, world.detonationCount());
    }

    private static void add(List<Sprite> sprites, Entity entity, Direction direction) {
        if (entity.isActive()) {
            sprites.add(new Sprite(entity.getPosition(), entity.symbol(), direction));
        }
    }
}
