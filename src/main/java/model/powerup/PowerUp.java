package model.powerup;

import model.common.Entity;
import model.common.Position;
import model.common.Updatable;
import model.player.Player;

public abstract class PowerUp extends Entity implements Updatable {

    public PowerUp(Position position) {
        super(position);
    }

    public abstract void applyTo(Player p);

    public abstract PowerUpType getType();

    @Override
    public void update(double dt) {
    }
}