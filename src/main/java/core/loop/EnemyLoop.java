package core.loop;

import core.GameEngine;
import core.GameWorld;
import model.enemy.BossEncounter;
import model.enemy.Enemy;

/** Memperbarui Normal Enemy dan Boss, mencatat skor enemy yang kalah, dan memunculkan boss berikutnya. */
public class EnemyLoop extends GameLoop {
    public EnemyLoop(GameEngine engine) {
        super(engine, "EnemyLoop", 100);
    }

    @Override
    protected void tick(double dt) {
        GameWorld w = engine.getWorld();
        w.writeLock().lock();
        try {
            for (Enemy e : w.getEnemies().getAll()) {
                if (e.isAlive()) {
                    e.update(dt, w);
                } else {
                    // Dihapus di sini juga supaya skor tiap enemy tercatat tepat sekali.
                    engine.getScoreManager().addKill(e);
                    w.getEnemies().remove(e);
                }
            }
            BossEncounter encounter = w.getBossEncounter();
            if (encounter != null) {
                encounter.onBossDefeated(w);
            }
        } finally {
            w.writeLock().unlock();
        }
    }
}
