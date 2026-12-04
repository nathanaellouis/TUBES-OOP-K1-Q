package core.loop;

import core.GameEngine;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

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

    public synchronized void startAll() {
        if (executor != null) return;
        AtomicInteger counter = new AtomicInteger(1);
        executor = Executors.newScheduledThreadPool(loops.size(), r -> {
            Thread t = new Thread(r, "NangorLoop-" + counter.getAndIncrement());
            t.setDaemon(true);
            return t;
        });
        for (GameLoop loop : loops) {
            executor.scheduleAtFixedRate(loop, loop.getPeriodMs(), loop.getPeriodMs(), TimeUnit.MILLISECONDS);
        }
    }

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