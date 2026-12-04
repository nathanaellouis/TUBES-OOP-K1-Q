package core.loop;

import core.GameEngine;
import core.state.GameStateType;

public abstract class GameLoop implements Runnable {
    protected final GameEngine engine;
    private final String threadName;
    private final long periodMs;
    private volatile boolean running = true;

    protected GameLoop(GameEngine engine, String threadName, long periodMs) {
        this.engine = engine;
        this.threadName = threadName;
        this.periodMs = periodMs;
    }

    @Override
    public final void run() {
        if (!running) return;
        if (engine.getStateType() != GameStateType.PLAYING) return;
        try {
            tick(periodMs / 1000.0);
        } catch (RuntimeException e) {
            System.err.println("[" + threadName + "] error: " + e.getMessage());
        }
    }

    public void stop() { running = false; }

    protected abstract void tick(double dt);

    public String getThreadName() { return threadName; }
    public long getPeriodMs() { return periodMs; }
}