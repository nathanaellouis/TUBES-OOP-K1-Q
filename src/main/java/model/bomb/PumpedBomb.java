package model.bomb;

import model.common.Position;
import model.player.BombType;
import model.player.Player;

public class PumpedBomb extends Bomb {

    public PumpedBomb(Player owner, Position position) {
        super(owner, position, 4.5, Math.min(owner.getBlastRange() + 2, 7));
    }

    @Override
    public BombType getType() {
        return BombType.PUMPED;
    }

    @Override
    public int getBossDamage() {
        return 2;
    }

    @Override
    public String getSpriteKey() {
        return "bomb_pumped";
    }

    @Override
    public char getSymbol() {
        return 'O';
    }
}