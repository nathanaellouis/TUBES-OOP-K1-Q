package core.loop;

import core.GameEngine;

/** Mengurangi timer tiap 1 detik dan memeriksa kondisi akhir. */
public class TimerLoop extends GameLoop {
    public TimerLoop(GameEngine engine) {
        super(engine, "TimerLoop", 1000);
    }

    @Override
    protected void tick(double dt) {
        engine.getTimer().tick();
        engine.update(dt); // PlayingState.update -> checkGameOver
    }
}
