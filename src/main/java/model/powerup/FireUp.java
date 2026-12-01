package model.powerup;

import model.common.Position;
import model.player.Player;

public class FireUp extends PowerUp {

    public FireUp(Position position) {
        super(position);
    }

    @Override
    public void applyTo(Player p) {
        p.increaseRange();
    }

    @Override
    public PowerUpType getType() {
        return PowerUpType.FIRE_UP;
    }

    @Override
    public String getSpriteKey() {
        return "powerup_fireup";
    }

    @Override
    public char getSymbol() {
        return 'f';
    }
}