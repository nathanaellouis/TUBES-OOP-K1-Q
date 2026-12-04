package core.loop;

import core.GameEngine;
import core.GameWorld;
import model.enemy.BossEncounter;
import model.enemy.Enemy;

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
