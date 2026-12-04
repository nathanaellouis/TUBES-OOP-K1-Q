package model.bomb;

import core.GameWorld;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import model.block.Block;
import model.common.Damageable;
import model.common.Entity;
import model.common.Position;
import model.common.Updatable;
import model.enemy.Enemy;
import model.map.BlastTrace;
import model.map.BlockDestroyed;
import model.player.Player;
import model.powerup.PowerUp;
import model.powerup.PowerUpFactory;

public class Explosion extends Entity implements Updatable {
    private static final double DEFAULT_DURATION = 0.5;
    private static final Random RNG = new Random();

    private Position center;
    private int blastRange;
    private double duration;
    private Player owner;
    private int bossDamage;
    private Set<Position> affectedTiles;
    private Set<Damageable> hitTargets;

    public Explosion(Position center, int blastRange, Player owner, int bossDamage) {
        super(center);
        this.center = center;
        this.blastRange = blastRange;
        this.duration = DEFAULT_DURATION;
        this.owner = owner;
        this.bossDamage = bossDamage;
        this.affectedTiles = new HashSet<>();
        this.hitTargets = new HashSet<>();
        this.affectedTiles.add(center);
    }

    public void computeSpread(GameWorld w) {
        affectedTiles.clear();
        affectedTiles.add(center);

        if (w == null || w.getCurrentMap() == null) {
            return;
        }

        BlastTrace trace = w.getCurrentMap().traceBlast(center, blastRange);
        affectedTiles.addAll(trace.affected());

        boolean isPumped = (bossDamage >= 2);
        for (Block block : trace.blocksHit()) {
            Optional<BlockDestroyed> destroyedOpt = w.getCurrentMap().destroyBlockAt(block.getPosition(), isPumped);
            if (destroyedOpt.isPresent()) {
                BlockDestroyed destroyed = destroyedOpt.get();
                if (destroyed.drop().isPresent()) {
                    PowerUp pu = PowerUpFactory.fromMapSymbol(destroyed.drop().get(), destroyed.position());
                    w.addPowerUp(pu);
                } else {
                    Optional<PowerUp> randomDrop = PowerUpFactory.rollDrop(destroyed.position(), RNG);
                    if (randomDrop.isPresent()) {
                        w.addPowerUp(randomDrop.get());
                    }
                }
            }
        }
    }

    public boolean covers(Position p) {
        return affectedTiles.contains(p);
    }

    public void applyEffects(GameWorld w) {
        if (w == null || !isActive()) {
            return;
        }

        for (Player p : w.getAlivePlayers()) {
            if (covers(p.getPosition()) && !hitTargets.contains(p)) {
                if (p.takeDamage(1)) {
                    hitTargets.add(p);
                    if (p.isNeedsRespawn()) {
                        p.respawn(w);
                    }
                }
            }
        }

        for (Enemy e : w.getEnemies().getAll()) {
            if (e.isActive() && covers(e.getPosition()) && !hitTargets.contains(e)) {
                e.onExplosionHit(this);
                hitTargets.add(e);
            }
        }

        List<Bomb> triggeredBombs = new ArrayList<>();
        for (Bomb b : w.getBombs().getAll()) {
            if (b.isActive() && !b.isExploded() && covers(b.getPosition())) {
                triggeredBombs.add(b);
            }
        }
        for (Bomb b : triggeredBombs) {
            Explosion chain = b.trigger(w);
            if (chain != null) {
                w.addExplosion(chain);
            }
        }
    }

    @Override
    public void update(double dt) {
        if (!isActive()) {
            return;
        }
        duration -= dt;
        if (duration <= 0) {
            duration = 0;
            deactivate();
        }
    }

    @Override
    public String getSpriteKey() {
        return "explosion";
    }

    @Override
    public char getSymbol() {
        return '*';
    }

    public Position getCenter() {
        return center;
    }

    public int getBlastRange() {
        return blastRange;
    }

    public double getDuration() {
        return duration;
    }

    public Player getOwner() {
        return owner;
    }

    public int getBossDamage() {
        return bossDamage;
    }

    public Set<Position> getAffectedTiles() {
        return affectedTiles;
    }
}