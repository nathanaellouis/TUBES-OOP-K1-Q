package core.state;

import core.GameEngine;

public class PlayingState extends GameState {

    public PlayingState(GameEngine engine) {
        super(engine);
    }

    @Override
    public void handleInput(InputAction a) {
        switch (a) {
            case PAUSE -> engine.pause();
            default -> {
            }
        }
    }

    @Override
    public void update(double dt) {
        engine.checkGameOver();
    }

    @Override
    public GameStateType getType() { return GameStateType.PLAYING; }
}
