package core.state;

import core.GameEngine;

/** Pause (F09.5): Resume, Restart, Menu Utama. */
public class PausedState extends GameState {
    public static final String[] OPTIONS = { "Resume", "Restart", "Menu Utama" };

    private int selectedIndex = 0;

    public PausedState(GameEngine engine) {
        super(engine);
    }

    @Override
    public void handleInput(InputAction a) {
        switch (a) {
            case MENU_UP -> selectedIndex = (selectedIndex - 1 + OPTIONS.length) % OPTIONS.length;
            case MENU_DOWN -> selectedIndex = (selectedIndex + 1) % OPTIONS.length;
            case PAUSE, BACK -> engine.resume();
            case CONFIRM -> {
                switch (selectedIndex) {
                    case 0 -> engine.resume();
                    case 1 -> engine.restart();
                    case 2 -> engine.backToMenu();
                    default -> { }
                }
            }
            default -> { } // aksi lain diabaikan saat pause
        }
    }

    public int getSelectedIndex() { return selectedIndex; }

    @Override
    public GameStateType getType() { return GameStateType.PAUSED; }
}