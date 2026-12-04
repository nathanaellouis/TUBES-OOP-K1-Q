package model.enemy;

import core.GameWorld;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.Random;
import model.common.Position;

/** Urutan boss Black Fortress: Cerberus, lalu Altair muncul di arena yang sama (F05.3.6). */
public class BossEncounter {

    private final Position arena;
    private final Random rng;
    private final Queue<BossEnemy> queue = new ArrayDeque<>();
    private volatile BossEnemy current;

    public BossEncounter(Position arena, Random rng) {
        this.arena = arena;
        this.rng = rng;
        reset();
    }

    public final void reset() {
        queue.clear();
        queue.add(new Cerberus(arena, rng));
        queue.add(new Altair(arena, rng));
        current = queue.poll();
    }

    /**
     * Dipanggil EnemyLoop tiap tick. Kalau boss sekarang sudah kalah, boss berikutnya
     * dimunculkan di arena (atau petak kosong terdekat kalau arena sedang ditempati).
     */
    public void onBossDefeated(GameWorld w) {
        if (current == null || current.isAlive()) {
            return;
        }
        BossEnemy next = queue.poll();
        if (next != null) {
            next.setPosition(w.getCurrentMap().findNearestWalkable(arena, p -> !w.isOccupied(p)).orElse(arena));
            w.getEnemies().add(next);
        }
        current = next;
    }

    public BossEnemy getCurrent() {
        return current;
    }

    public boolean isCleared() {
        return current == null;
    }

    public Position getArena() {
        return arena;
    }
}
