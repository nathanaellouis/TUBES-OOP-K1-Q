package exception;

/** Dilempar saat input pemain tidak sesuai pilihan (F09.1.2 #6). */
public class InvalidInputException extends GameException {
    public InvalidInputException(String msg) {
        super(msg);
    }
}