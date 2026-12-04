package exception;

/** Kelas dasar semua exception di Nangor Blast. */
public abstract class GameException extends Exception {
    public GameException(String msg) {
        super(msg);
    }
}