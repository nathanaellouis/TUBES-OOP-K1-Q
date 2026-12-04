package core.input;

import core.GameWorld;

/**
 * Command pattern: satu aksi pemain yang dibungkus menjadi objek.
 *
 * Thread input (KeyboardController) tidak mengubah state game secara langsung,
 * karena akan balapan dengan game loop. Ia hanya membuat Command dan
 * memasukkannya ke BlockingQueue&lt;Command&gt;; PlayerActionLoop yang
 * memanggil execute(world) satu per satu. Jalur yang sama dipakai
 * single-player maupun co-op.
 */
public interface Command {

    /** Jalankan aksi terhadap world. Dipanggil oleh PlayerActionLoop, bukan thread input. */
    void execute(GameWorld world);
}
