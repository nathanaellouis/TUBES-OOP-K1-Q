package exception;

/**
 * Gagal memuat map: file tidak ada, tidak bisa dibaca, atau formatnya rusak
 * (karakter tak dikenal, baris kurang, directive salah).
 *
 * Checked exception karena pemanggil (GameEngine saat Start Game) memang
 * harus menangani kasus ini: tampilkan pesan dan jangan masuk PLAYING (F00.3.7).
 */
public class MapLoadException extends GameException {

    public MapLoadException(String message) {
        super(message);
    }

    public MapLoadException(String message, Throwable cause) {
        super(message);
        initCause(cause);
    }
}
