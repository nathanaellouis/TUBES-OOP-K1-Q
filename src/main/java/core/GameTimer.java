package core;

public class GameTimer {
    public static final int INITIAL_SECONDS = 300;

    private volatile int remainingSeconds = INITIAL_SECONDS;
    private volatile boolean unlimited;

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

    public synchronized void reset() {
        remainingSeconds = INITIAL_SECONDS;
    }
}
