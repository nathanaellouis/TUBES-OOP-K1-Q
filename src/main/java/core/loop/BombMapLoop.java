package core.loop;

import core.GameEngine;
import core.GameWorld;
import model.bomb.Bomb;
import model.bomb.Explosion;
import model.player.Player;

/** Memperbarui bomb, explosion, dan mekanisme map. */
public class BombMapLoop extends GameLoop {
    public BombMapLoop(GameEngine engine) {
        super(engine, "BombMapLoop", 50);
    }

    @Override
    protected void tick(double dt) {
        GameWorld w = engine.getWorld();
        w.writeLock().lock();
        try {
            for (Bomb b : w.getBombs().getAll()) {
                b.update(dt);
                b.updateSlide(w);
                if (b.isReadyToExplode()) {
                    Explosion e = b.trigger(w);
                    if (e != null) {
                        w.addExplosion(e);
                    }
                }
            }
            // Rantai ledakan: applyEffects memicu bomb dalam jangkauan; tiap bomb hanya bisa trigger sekali.
            for (Explosion e : w.getExplosions().getAll()) {
                e.applyEffects(w);
                e.update(dt);
            }
            if (w.getCurrentMap() != null) {
                w.getCurrentMap().update(dt);
            }
            // Damage dari sumber mana pun (enemy, boss, laser) diselesaikan di satu tempat (F01.2.4).
            for (Player p : w.getPlayers()) {
                if (p.isNeedsRespawn()) {
                    p.respawn(w);
                }
            }
            w.getBombs().removeInactive();
            w.getExplosions().removeInactive();
            w.getPowerUps().removeInactive();
        } finally {
            w.writeLock().unlock();
        }
    }
}
