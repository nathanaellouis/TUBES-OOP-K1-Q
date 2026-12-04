package core.input;

import core.GameWorld;

public interface Command {

    void execute(GameWorld world);
}
