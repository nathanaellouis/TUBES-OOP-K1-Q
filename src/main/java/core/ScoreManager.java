package core;

import model.enemy.Enemy;

public class ScoreManager {
    public static final int PER_LIFE = 100;
    public static final int PER_SECOND = 10;

    private int score = 0;

    public synchronized void addKill(Enemy e) {
        if (e == null) {
            throw new IllegalArgumentException("Enemy tidak boleh null");
        }
        score += e.getScoreValue();
    }

    public synchronized void applyWinBonus(int totalLives, int sec) {
        score += Math.max(0, totalLives) * PER_LIFE + Math.max(0, sec) * PER_SECOND;
    }

    public synchronized int getScore() {
        return score;
    }

    public synchronized void reset() {
        score = 0;
    }
}