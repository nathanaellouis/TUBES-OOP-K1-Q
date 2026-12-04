package core.loop;

import core.GameEngine;
import core.state.GameStateType;

/** Kelas dasar semua loop. Tiap loop berjalan di thread sendiri (F09.3). */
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

    /** Dipanggil executor tiap periodMs. */
    @Override
    public final void run() {
        if (!running) return;
        if (engine.getStateType() != GameStateType.PLAYING) return; // F09.5: pause membekukan semua
        try {
            tick(periodMs / 1000.0);
        } catch (RuntimeException e) {
            // Tanpa catch ini, satu error membuat executor diam-diam menghentikan loop selamanya.
            System.err.println("[" + threadName + "] error: " + e.getMessage());
        }
    }

    public void stop() { running = false; }

    /** Isi pekerjaan tiap loop. dt = selang waktu dalam detik. */
    protected abstract void tick(double dt);

    public String getThreadName() { return threadName; }
    public long getPeriodMs() { return periodMs; }
}