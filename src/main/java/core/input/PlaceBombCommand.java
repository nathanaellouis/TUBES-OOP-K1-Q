package core.input;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;

import core.GameWorld;
import exception.InvalidActionException;
import model.player.Player;

/** Pasang bomb jenis yang sedang dipilih di petak pemain (F02.3.1). */
public final class PlaceBombCommand implements Command {

    private static final Logger LOG = System.getLogger(PlaceBombCommand.class.getName());

    private final Player player;

    public PlaceBombCommand(Player player) {
        this.player = player;
    }

    public Player getPlayer() {
        return player;
    }

    @Override
    public void execute(GameWorld world) {
        try {
            player.placeBomb(world);
        } catch (InvalidActionException e) {
            // Bomb tidak jadi dipasang (misalnya kapasitas penuh atau petak sudah ada bomb).
            // Aksi gagal cukup diabaikan: state game tidak berubah dan loop tetap jalan.
            LOG.log(Level.DEBUG, "PlaceBombCommand diabaikan: " + e.getMessage());
        }
    }

    @Override
    public String toString() {
        return "PLACE_BOMB";
    }
}
