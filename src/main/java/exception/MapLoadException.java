package exception;

public class MapLoadException extends GameException {

    public MapLoadException(String message) {
        super(message);
    }

    public MapLoadException(String message, Throwable cause) {
        super(message);
        initCause(cause);
    }
}
