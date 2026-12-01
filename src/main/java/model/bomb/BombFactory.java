package model.bomb;

import model.common.Position;
import model.player.BombType;
import model.player.Player;

public class BombFactory {

    public static Bomb create(BombType type, Player owner, Position position) {
        switch (type) {
            case NORMAL:
                return new NormalBomb(owner, position);
            case PUMPED:
                return new PumpedBomb(owner, position);
            case REMOTE:
                return new RemoteBomb(owner, position);
            default:
                throw new IllegalArgumentException("Jenis bomb tidak dikenal: " + type);
        }
    }
}