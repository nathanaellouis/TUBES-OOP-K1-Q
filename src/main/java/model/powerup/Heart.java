package model.powerup;

import model.common.Position;
import model.player.Player;

public class Heart extends PowerUp {

    public Heart(Position position) {
        super(position);
    }

    @Override
    public void applyTo(Player p) {
        p.addLife();
    }

    @Override
    public PowerUpType getType() {
        return PowerUpType.HEART;
    }

    @Override
    public String getSpriteKey() {
        return "powerup_heart";
    }

    @Override
    public char getSymbol() {
        return 'h';
    }
}