package model.bomb;

import model.common.Position;
import model.player.BombType;
import model.player.Player;

public class RemoteBomb extends Bomb {

    public RemoteBomb(Player owner, Position position) {
        super(owner, position, Double.POSITIVE_INFINITY, owner.getBlastRange());
    }

    @Override
    public void update(double dt) {
        if (exploded || !isActive()) {
            return;
        }
        if (sliding && slideCooldown > 0) {
            slideCooldown -= dt;
        }
    }

    @Override
    public boolean isReadyToExplode() {
        return false;
    }

    @Override
    public BombType getType() {
        return BombType.REMOTE;
    }

    @Override
    public int getBossDamage() {
        return 1;
    }

    @Override
    public String getSpriteKey() {
        return "bomb_remote";
    }

    @Override
    public char getSymbol() {
        return '@';
    }
}