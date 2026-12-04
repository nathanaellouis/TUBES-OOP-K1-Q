package core.loop;

import core.GameEngine;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Menjalankan 4 loop secara paralel dengan ScheduledExecutorService. */
public class GameLoopManager {
    private final List<GameLoop> loops;
    private ScheduledExecutorService executor;

    public GameLoopManager(GameEngine engine) {
        loops = List.of(
            new PlayerActionLoop(engine),
            new EnemyLoop(engine),
            new BombMapLoop(engine),
            new TimerLoop(engine)
        );
    }

    /** Mulai semua loop. Aman dipanggil berkali-kali: hanya jalan sekali. */
    public synchronized void startAll() {
        if (executor != null) return;
        AtomicInteger counter = new AtomicInteger(1);
        executor = Executors.newScheduledThreadPool(loops.size(), r -> {
            Thread t = new Thread(r, "NangorLoop-" + counter.getAndIncrement());
            t.setDaemon(true); // thread ikut mati saat program ditutup
            return t;
        });
        for (GameLoop loop : loops) {
            executor.scheduleAtFixedRate(loop, loop.getPeriodMs(), loop.getPeriodMs(), TimeUnit.MILLISECONDS);
        }
    }

    /** Hentikan semua loop. */
    public synchronized void stopAll() {
        for (GameLoop loop : loops) loop.stop();
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    public void shutdown() {
        stopAll();
    }

    public synchronized boolean isRunning() {
        return executor != null;
    }
}