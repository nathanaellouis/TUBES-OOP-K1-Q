package core.input;

import core.GameWorld;
import model.player.Player;

/** Ledakkan seluruh Remote Bomb aktif milik pemain (F02.3.3). */
public final class DetonateCommand implements Command {

    private final Player player;

    public DetonateCommand(Player player) {
        this.player = player;
    }

    public Player getPlayer() {
        return player;
    }

    @Override
    public void execute(GameWorld world) {
        player.detonateRemote(world);
    }

    @Override
    public String toString() {
        return "DETONATE";
    }
}
