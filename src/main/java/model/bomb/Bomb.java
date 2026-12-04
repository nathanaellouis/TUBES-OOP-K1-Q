package model.bomb;

import core.GameWorld;
import java.util.HashSet;
import java.util.Set;
import model.common.Direction;
import model.common.Entity;
import model.common.Position;
import model.common.Updatable;
import model.player.BombType;
import model.player.Player;

public abstract class Bomb extends Entity implements Updatable {
    protected Player owner;
    protected double fuseTime;
    protected int blastRange;
    protected boolean exploded;
    protected Set<Player> passableBy;

    // Atribut bonus B02
    protected boolean sliding;
    protected Direction slideDir;
    protected double slideSpeed;
    protected double slideCooldown;

    public Bomb(Player owner, Position position, double fuseTime, int blastRange) {
        super(position);
        this.owner = owner;
        this.fuseTime = fuseTime;
        this.blastRange = blastRange;
        this.exploded = false;
        this.passableBy = new HashSet<>();
        if (owner != null) {
            this.passableBy.add(owner);
        }
        this.sliding = false;
        this.slideDir = null;
        this.slideSpeed = 8.0;
        this.slideCooldown = 0.0;
    }

    @Override
    public void update(double dt) {
        if (exploded || !isActive()) {
            return;
        }
        fuseTime -= dt;
        if (sliding && slideCooldown > 0) {
            slideCooldown -= dt;
        }
    }

    public boolean isReadyToExplode() {
        return isActive() && !exploded && fuseTime <= 0;
    }

    public Explosion trigger(GameWorld w) {
        if (exploded) {
            return null;
        }
        exploded = true;
        sliding = false;
        deactivate();

        if (owner != null) {
            owner.onBombFinished();
        }

        Explosion explosion = new Explosion(getPosition(), this.blastRange, this.owner, getBossDamage());
        if (w != null) {
            explosion.computeSpread(w);
        }
        return explosion;
    }

    public void allowPass(Player p) {
        if (p != null) {
            passableBy.add(p);
        }
    }

    public boolean isPassableFor(Player p) {
        return passableBy.contains(p);
    }

    public void onPlayerLeft(Player p) {
        passableBy.remove(p);
    }

    public boolean kick(Direction d) {
        if (exploded || !isActive() || d == null) {
            return false;
        }
        this.sliding = true;
        this.slideDir = d;
        this.slideCooldown = 0.0;
        return true;
    }

    public void updateSlide(GameWorld w) {
        if (sliding && !exploded && slideCooldown <= 0) {
            slideStep(w);
        }
    }

    protected void slideStep(GameWorld w) {
        if (!sliding || slideDir == null || w == null) {
            return;
        }

        Position next = getPosition().translate(slideDir);
        if (w.isBlocked(next) || w.isOccupied(next)) {
            sliding = false;
            slideDir = null;
            return;
        }

        setPosition(next);
        passableBy.clear();
        slideCooldown = 1.0 / slideSpeed;
    }

    public abstract BombType getType();

    public abstract int getBossDamage();

    public Player getOwner() {
        return owner;
    }

    public double getFuseTime() {
        return fuseTime;
    }

    public int getBlastRange() {
        return blastRange;
    }

    public boolean isExploded() {
        return exploded;
    }

    public boolean isSliding() {
        return sliding;
    }
}