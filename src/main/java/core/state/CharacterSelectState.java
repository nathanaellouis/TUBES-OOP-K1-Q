package core.state;

import core.GameEngine;
import exception.InvalidInputException;
import model.player.PlayerCharacter;

public class CharacterSelectState extends GameState {
    public static final PlayerCharacter[] ROSTER = PlayerCharacter.values();

    private final GameMode mode;
    private final int[] cursor = { 0, 1 };
    private final boolean[] locked = new boolean[2];

    public CharacterSelectState(GameEngine engine, GameMode mode) {
        super(engine);
        this.mode = mode;
    }

    public int playerCount() {
        return mode == GameMode.LOCAL_COOP ? 2 : 1;
    }

    @Override
    public void handleInput(InputAction a) throws InvalidInputException {
        handlePlayerInput(0, a);
    }

    @Override
    public void handlePlayerInput(int player, InputAction a) throws InvalidInputException {
        if (player < 0 || player >= playerCount()) {
            return;
        }
        switch (a) {
            case MOVE_LEFT -> move(player, -1);
            case MOVE_RIGHT -> move(player, +1);
            case PLACE_BOMB, CONFIRM -> toggleLock(player);
            case BACK -> back();
            case MOVE_UP, MOVE_DOWN, MENU_UP, MENU_DOWN ->
                throw new InvalidInputException("Gunakan Kiri/Kanan untuk memilih karakter");
            default -> { }
        }
    }

    private void move(int player, int step) throws InvalidInputException {
        if (locked[player]) {
            throw new InvalidInputException("Pemain " + (player + 1) + " sudah mengunci, tekan lagi untuk batal");
        }
        int n = ROSTER.length;
        int next = cursor[player];
        do {
            next = (next + step + n) % n;
        } while (takenByOther(player, next));
        cursor[player] = next;
    }

    private void toggleLock(int player) throws InvalidInputException {
        if (locked[player]) {
            locked[player] = false;
            return;
        }
        if (takenByOther(player, cursor[player])) {
            throw new InvalidInputException(ROSTER[cursor[player]].getDisplayName() + " sudah dipilih pemain lain");
        }
        locked[player] = true;
        if (allLocked()) {
            start();
        }
    }

    private void back() {
        if (locked[0] || locked[1]) {
            locked[0] = false;
            locked[1] = false;
        } else {
            engine.backToMenu();
        }
    }

    public boolean takenByOther(int player, int index) {
        int other = 1 - player;
        return other < playerCount() && locked[other] && cursor[other] == index;
    }

    private boolean allLocked() {
        for (int i = 0; i < playerCount(); i++) {
            if (!locked[i]) {
                return false;
            }
        }
        return true;
    }

    private void start() {
        engine.setCharacters(ROSTER[cursor[0]], ROSTER[cursor[1]]);
        engine.startNewGame(mode);
        if (engine.getCurrentState() == this) {
            locked[0] = false;
            locked[1] = false;
        }
    }

    public GameMode getMode()              { return mode; }
    public int getCursor(int player)       { return cursor[player]; }
    public boolean isLocked(int player)    { return locked[player]; }

    @Override
    public GameStateType getType() { return GameStateType.CHARACTER_SELECT; }
}
