package core;

import controller.KeyboardController;
import view.GameWindow;

import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.SwingUtilities;

/** Titik masuk program: buat engine (Model), jendela (View), keyboard (Controller). */
public class Main {
    public static void main(String[] args) {
        GameEngine engine = new GameEngine();
        SwingUtilities.invokeLater(() -> {
            GameWindow window = new GameWindow(engine);
            KeyboardController keys = new KeyboardController(engine);
            window.addKeyListener(keys);
            window.addWindowFocusListener(new WindowAdapter() {
                @Override
                public void windowLostFocus(WindowEvent e) {
                    keys.releaseAll();
                }
            });
            window.start();
        });
    }
}