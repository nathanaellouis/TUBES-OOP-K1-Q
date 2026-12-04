package model.powerup;

import model.common.Position;
import model.player.Player;

public class BombUp extends PowerUp {

    public BombUp(Position position) {
        super(position);
    }

    @Override
    public void applyTo(Player p) {
        p.increaseCapacity();
    }

    @Override
    public PowerUpType getType() {
        return PowerUpType.BOMB_UP;
    }

    @Override
    public String getSpriteKey() {
        return "powerup_bombup";
    }

    @Override
    public char getSymbol() {
        return '+';
    }
}