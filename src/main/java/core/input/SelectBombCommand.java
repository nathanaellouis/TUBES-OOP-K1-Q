package core.input;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;

import core.GameWorld;
import exception.InvalidActionException;
import model.player.BombType;
import model.player.Player;

/** Pilih jenis bomb untuk pemasangan berikutnya (F02.3, F02.3.2). */
public final class SelectBombCommand implements Command {

    private static final Logger LOG = System.getLogger(SelectBombCommand.class.getName());

    private final Player player;
    private final BombType type;

    public SelectBombCommand(Player player, BombType type) {
        this.player = player;
        this.type = type;
    }

    public Player getPlayer() {
        return player;
    }

    public BombType getType() {
        return type;
    }

    @Override
    public void execute(GameWorld world) {
        try {
            player.selectBomb(type);
        } catch (InvalidActionException e) {
            // Pilihan bomb ditolak (misalnya Remote Bomb dipilih sebelum punya Remote Detonator).
            // Aksi gagal cukup diabaikan: state game tidak berubah dan loop tetap jalan.
            LOG.log(Level.DEBUG, "SelectBombCommand diabaikan: " + e.getMessage());
        }
    }

    @Override
    public String toString() {
        return "SELECT " + type;
    }
}
