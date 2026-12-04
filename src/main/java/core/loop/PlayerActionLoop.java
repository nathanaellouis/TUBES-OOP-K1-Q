package core.loop;

import core.GameEngine;
import core.GameWorld;
import core.input.Command;
import model.player.Player;

/** Memproses aksi pemain dari antrean Command (Command Pattern). */
public class PlayerActionLoop extends GameLoop {
    private static final int MAX_PER_TICK = 20; // batas biar loop tidak macet kalau antrean banjir

    public PlayerActionLoop(GameEngine engine) {
        super(engine, "PlayerActionLoop", 16);
    }

    @Override
    protected void tick(double dt) {
        GameWorld w = engine.getWorld();
        w.writeLock().lock();
        try {
            for (Player p : w.getPlayers()) {
                p.update(dt); // cooldown gerak dan invulnerability
            }
            Command c;
            int n = 0;
            while (n < MAX_PER_TICK && (c = engine.pollCommand()) != null) {
                c.execute(w);
                n++;
            }
        } finally {
            w.writeLock().unlock(); // selalu dilepas, walau execute error
        }
    }
}