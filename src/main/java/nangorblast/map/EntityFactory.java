package nangorblast.map;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import nangorblast.block.Block;
import nangorblast.block.DestructibleBlock;
import nangorblast.block.IndestructibleBlock;
import nangorblast.block.ReinforcedBlock;
import nangorblast.boss.Draco;
import nangorblast.enemy.Enemy;
import nangorblast.enemy.NormalEnemy;
import nangorblast.model.Position;
import nangorblast.powerup.PowerUp;
import nangorblast.powerup.PowerUpType;

/** Factory entitas dari simbol file map (legenda F07.2). */
public class EntityFactory {
    public static final char INDESTRUCTIBLE = '#';
    public static final char DESTRUCTIBLE = 'D';
    public static final char REINFORCED = 'R';

    public boolean isBlockSymbol(char symbol) {
        return symbol == INDESTRUCTIBLE || symbol == DESTRUCTIBLE || symbol == REINFORCED;
    }

    /** @throws IllegalArgumentException jika simbol bukan simbol block */
    public Block createBlock(char symbol, Position p) {
        return switch (symbol) {
            case INDESTRUCTIBLE -> new IndestructibleBlock(p);
            case DESTRUCTIBLE -> new DestructibleBlock(p);
            case REINFORCED -> new ReinforcedBlock(p);
            default -> throw new IllegalArgumentException("Bukan simbol block: '" + symbol + "'");
        };
    }

    public List<Enemy> createEnemies(MapGrid map) {
        var spawns = map.enemySpawns();
        var reserved = new HashSet<>(spawns);
        reserved.add(map.playerSpawn());
        reserved.add(map.bossSpawn());
        reserved.add(map.exit());
        List<Enemy> enemies = new ArrayList<>();
        for (int i = 0; i < spawns.size(); i++) {
            enemies.add(new NormalEnemy(spawns.get(i), map, i % 2 == 1, reserved));
        }
        Draco boss = new Draco(map.bossSpawn());
        boss.setBossArea(map.bossArea());
        enemies.add(boss);
        return enemies;
    }

    /** Membuat power-up dari simbol {@code PowerUp.symbol()}. @throws IllegalArgumentException jika tidak dikenal */
    public PowerUp createPowerUp(char symbol, Position p) {
        for (PowerUpType type : PowerUpType.values()) {
            PowerUp powerUp = new PowerUp(p, type);
            if (powerUp.symbol() == symbol) {
                return powerUp;
            }
        }
        throw new IllegalArgumentException("Bukan simbol power-up: '" + symbol + "'");
    }
}
