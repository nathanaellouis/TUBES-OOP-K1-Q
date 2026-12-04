package core.state;

import core.GameEngine;

public class LoseState extends GameState {

    public LoseState(GameEngine engine) {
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
    public GameStateType getType() { return GameStateType.LOSE; }
}
