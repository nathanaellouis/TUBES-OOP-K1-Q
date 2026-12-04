package core;

/** Timer permainan: mulai 300 detik, berkurang 1 tiap detik (F00.2 #6). */
public class GameTimer {
    public static final int INITIAL_SECONDS = 300;

    private volatile int remainingSeconds = INITIAL_SECONDS;
    // Testing Mode: waktu tidak berjalan dan tidak pernah habis.
    private volatile boolean unlimited;

    /** Dipanggil TimerLoop tiap 1 detik. Tidak pernah turun di bawah 0. */
    public synchronized void tick() {
        if (!unlimited && remainingSeconds > 0) {
            remainingSeconds--;
        }
    }

    public boolean isTimeUp() {
        return !unlimited && remainingSeconds <= 0;
    }

    public void setUnlimited(boolean unlimited) {
        this.unlimited = unlimited;
    }

    public boolean isUnlimited() {
        return unlimited;
    }

    public int getRemaining() {
        return remainingSeconds;
    }

    /** Dipanggil saat restart (F00.4). */
    public synchronized void reset() {
        remainingSeconds = INITIAL_SECONDS;
    }
}
