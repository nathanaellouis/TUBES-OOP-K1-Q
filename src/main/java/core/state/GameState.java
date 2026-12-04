package core.state;

import core.GameEngine;
import exception.InvalidInputException;

public abstract class GameState {
    protected final GameEngine engine;

    protected GameState(GameEngine engine) {
        this.engine = engine;
    }

    public void enter() { }

    public void exit() { }

    public abstract void handleInput(InputAction a) throws InvalidInputException;

    public void handlePlayerInput(int player, InputAction a) throws InvalidInputException {
        handleInput(a);
    }

    public void update(double dt) { }

    public abstract GameStateType getType();
}
