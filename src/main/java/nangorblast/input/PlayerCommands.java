package nangorblast.input;

import java.util.Map;
import java.util.function.BiConsumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.bomb.BombPlacementException;
import nangorblast.bomb.BombType;
import nangorblast.model.Direction;
import nangorblast.model.GameWorld;
import nangorblast.player.Player;

public final class PlayerCommands {
    private static final Logger LOG = LoggerFactory.getLogger(PlayerCommands.class);

    private PlayerCommands() { }

    public static Map<InputKey, Command> bindings() {
        return Map.ofEntries(
                Map.entry(InputKey.W, move(0, Direction.UP)),
                Map.entry(InputKey.A, move(0, Direction.LEFT)),
                Map.entry(InputKey.S, move(0, Direction.DOWN)),
                Map.entry(InputKey.D, move(0, Direction.RIGHT)),
                Map.entry(InputKey.SPACE, forPlayer(0, PlayerCommands::placeBomb)),
                Map.entry(InputKey.ONE, select(0, BombType.NORMAL)),
                Map.entry(InputKey.TWO, select(0, BombType.PUMPED)),
                Map.entry(InputKey.THREE, select(0, BombType.REMOTE)),
                Map.entry(InputKey.Q, forPlayer(0, Player::detonateRemoteBombs)),
                Map.entry(InputKey.UP, move(1, Direction.UP)),
                Map.entry(InputKey.LEFT, move(1, Direction.LEFT)),
                Map.entry(InputKey.DOWN, move(1, Direction.DOWN)),
                Map.entry(InputKey.RIGHT, move(1, Direction.RIGHT)),
                Map.entry(InputKey.ENTER, forPlayer(1, PlayerCommands::placeBomb)),
                Map.entry(InputKey.SEVEN, select(1, BombType.NORMAL)),
                Map.entry(InputKey.EIGHT, select(1, BombType.PUMPED)),
                Map.entry(InputKey.NINE, select(1, BombType.REMOTE)),
                Map.entry(InputKey.ZERO, forPlayer(1, Player::detonateRemoteBombs)));
    }

    private static Command move(int index, Direction direction) {
        return forPlayer(index, (player, world) -> player.move(direction, world));
    }

    private static Command select(int index, BombType type) {
        return forPlayer(index, (player, world) -> player.selectBombType(type));
    }

    private static Command forPlayer(int index, BiConsumer<Player, GameWorld> action) {
        return world -> {
            if (index < world.players().size()) {
                Player player = world.players().get(index);
                if (player.isAlive()) {
                    action.accept(player, world);
                }
            }
        };
    }

    private static void placeBomb(Player player, GameWorld world) {
        try {
            player.placeBomb(world);
        } catch (BombPlacementException rejected) {
            LOG.debug("Pemasangan bom ditolak: {}", rejected.getMessage());
        }
    }
}
