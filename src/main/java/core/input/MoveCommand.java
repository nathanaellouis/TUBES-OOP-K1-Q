package core.input;

import core.GameWorld;
import model.common.Direction;
import model.player.Player;

/** Gerak satu langkah ke arah tertentu (F01.2.3). */
public final class MoveCommand implements Command {

    private final Player player;
    private final Direction direction;

    public MoveCommand(Player player, Direction direction) {
        this.player = player;
        this.direction = direction;
    }

    public Player getPlayer() {
        return player;
    }

    public Direction getDirection() {
        return direction;
    }

    @Override
    public void execute(GameWorld world) {
        player.move(direction, world);
    }

    @Override
    public String toString() {
        return "MOVE " + direction;
    }
}
