package model.player;

import core.GameWorld;
import exception.InvalidActionException;
import model.common.Direction;

/**
 * STUB SEMENTARA milik Nathanael (model.player.Player). Berisi HANYA method yang
 * dipanggil oleh Command di core.input. Kalau nama method di Player asli beda,
 * yang perlu diubah cukup 4 baris execute() di MoveCommand, PlaceBombCommand,
 * SelectBombCommand, DetonateCommand. Otomatis diabaikan begitu Player asli ada di src/.
 */
public class Player {

    public void move(Direction direction, GameWorld world) {
    }

    public void placeBomb(GameWorld world) throws InvalidActionException {
    }

    public void selectBomb(BombType type) throws InvalidActionException {
    }

    public void detonateRemote(GameWorld world) {
    }
}
