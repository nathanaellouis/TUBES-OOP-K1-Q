package model.powerup;

import model.common.Position;
import model.player.Player;

public class RemoteDetonator extends PowerUp {

    public RemoteDetonator(Position position) {
        super(position);
    }

    @Override
    public void applyTo(Player p) {
        p.unlockRemote();
    }

    @Override
    public PowerUpType getType() {
        return PowerUpType.REMOTE_DETONATOR;
    }

    @Override
    public String getSpriteKey() {
        return "powerup_remote";
    }

    @Override
    public char getSymbol() {
        return 'r';
    }
}