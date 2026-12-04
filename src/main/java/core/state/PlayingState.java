package core.state;

import core.GameEngine;

/** Permainan berjalan (F09.3). */
public class PlayingState extends GameState {

    public PlayingState(GameEngine engine) {
        super(engine);
    }

    @Override
    public void handleInput(InputAction a) {
        switch (a) {
            case PAUSE -> engine.pause();
            default -> {
                // Gerak/bomb tidak lewat sini: KeyboardController langsung mengirim Command ke antrean.
            }
        }
    }

    /** Hanya saat PLAYING kondisi akhir diperiksa (F09.4). */
    @Override
    public void update(double dt) {
        engine.checkGameOver();
    }

    @Override
    public GameStateType getType() { return GameStateType.PLAYING; }
}
