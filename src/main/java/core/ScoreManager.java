package core;

import model.enemy.Enemy;

/** Pencatat skor bersama (F08, dipakai bersama di B04). */
public class ScoreManager {
    public static final int PER_LIFE = 100;
    public static final int PER_SECOND = 10;

    private int score = 0;

    /** Tambah skor saat Normal Enemy atau Boss dikalahkan. */
    public synchronized void addKill(Enemy e) {
        if (e == null) {
            throw new IllegalArgumentException("Enemy tidak boleh null");
        }
        score += e.getScoreValue();
    }

    /** Bonus hanya saat WIN (F08.1 #5). Co-op: totalLives = jumlah nyawa kedua pemain. */
    public synchronized void applyWinBonus(int totalLives, int sec) {
        score += Math.max(0, totalLives) * PER_LIFE + Math.max(0, sec) * PER_SECOND;
    }

    public synchronized int getScore() {
        return score;
    }

    /** Skor kembali 0 saat restart (F08.1 #7). */
    public synchronized void reset() {
        score = 0;
    }
}