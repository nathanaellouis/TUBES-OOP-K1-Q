package core.loop;

import core.GameEngine;

public class TimerLoop extends GameLoop {
    public TimerLoop(GameEngine engine) {
        super(engine, "TimerLoop", 1000);
    }

    @Override
    protected void tick(double dt) {
        engine.getTimer().tick();
        engine.update(dt);
    }
}
