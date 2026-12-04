package core.state;

import core.GameEngine;
import exception.InvalidInputException;

/** Kelas dasar State Pattern: tiap kondisi permainan punya perilaku sendiri. */
public abstract class GameState {
    protected final GameEngine engine;

    protected GameState(GameEngine engine) {
        this.engine = engine;
    }

    /** Dipanggil saat state ini mulai aktif. */
    public void enter() { }

    /** Dipanggil saat state ini ditinggalkan. */
    public void exit() { }

    /** Tiap state menangani input dengan caranya sendiri. */
    public abstract void handleInput(InputAction a) throws InvalidInputException;

    /**
     * Input yang diketahui pemiliknya (0 = Pemain 1, 1 = Pemain 2), dipakai layar pilih karakter.
     * Default: diperlakukan sama seperti input biasa.
     */
    public void handlePlayerInput(int player, InputAction a) throws InvalidInputException {
        handleInput(a);
    }

    /** Dipanggil berkala oleh loop. Default: tidak melakukan apa-apa. */
    public void update(double dt) { }

    public abstract GameStateType getType();
}
