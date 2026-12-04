package model.bomb;

import model.common.Position;
import model.player.BombType;
import model.player.Player;

public class NormalBomb extends Bomb {

    public NormalBomb(Player owner, Position position) {
        super(owner, position, 3.0, owner.getBlastRange());
    }

    @Override
    public BombType getType() {
        return BombType.NORMAL;
    }

    @Override
    public int getBossDamage() {
        return 1;
    }

    @Override
    public String getSpriteKey() {
        return "bomb_normal";
    }

    @Override
    public char getSymbol() {
        return 'o';
    }
}