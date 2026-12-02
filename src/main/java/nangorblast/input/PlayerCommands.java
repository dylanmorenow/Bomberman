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
        return Map.of(
                InputKey.W, move(0, Direction.UP),
                InputKey.A, move(0, Direction.LEFT),
                InputKey.S, move(0, Direction.DOWN),
                InputKey.D, move(0, Direction.RIGHT),
                InputKey.SPACE, forPlayer(0, PlayerCommands::placeBomb),
                InputKey.ONE, select(0, BombType.NORMAL),
                InputKey.TWO, select(0, BombType.PUMPED),
                InputKey.THREE, select(0, BombType.REMOTE),
                InputKey.Q, forPlayer(0, Player::detonateRemoteBombs));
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
