package core.state;

import core.GameEngine;

/** Menang (F09.4). Enter = main lagi, Esc = menu utama. */
public class WinState extends GameState {

    public WinState(GameEngine engine) {
        super(engine);
    }

    @Override
    public void handleInput(InputAction a) {
        switch (a) {
            case CONFIRM -> engine.restart();
            case BACK -> engine.backToMenu();
            default -> { }
        }
    }

    @Override
    public GameStateType getType() { return GameStateType.WIN; }
}