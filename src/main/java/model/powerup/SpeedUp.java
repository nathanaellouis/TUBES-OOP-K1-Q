package model.powerup;

import model.common.Position;
import model.player.Player;

public class SpeedUp extends PowerUp {

    public SpeedUp(Position position) {
        super(position);
    }

    @Override
    public void applyTo(Player p) {
        p.increaseSpeed();
    }

    @Override
    public PowerUpType getType() {
        return PowerUpType.SPEED_UP;
    }

    @Override
    public String getSpriteKey() {
        return "powerup_speedup";
    }

    @Override
    public char getSymbol() {
        return 's';
    }
}