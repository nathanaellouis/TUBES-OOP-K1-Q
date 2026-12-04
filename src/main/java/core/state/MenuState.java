package core.state;

import core.GameEngine;
import exception.InvalidInputException;

/** Menu utama (F09.1): Start 1P, Start 2P [B04], Testing Mode, How to Play, Exit. */
public class MenuState extends GameState {
    public static final String[] OPTIONS = {
        "Start Game (1 Pemain)", "Start Game (2 Pemain)", "Testing Mode", "How to Play", "Exit"
    };

    private int selectedIndex = 0;
    private GameMode selectedMode = GameMode.SINGLE_PLAYER;
    private boolean showingHowToPlay = false;

    public MenuState(GameEngine engine) {
        super(engine);
    }

    @Override
    public void handleInput(InputAction a) throws InvalidInputException {
        if (showingHowToPlay) {
            if (a == InputAction.BACK || a == InputAction.CONFIRM) {
                toggleHowToPlay();
                return;
            }
            throw new InvalidInputException("Tekan Enter atau Esc untuk kembali ke menu");
        }
        switch (a) {
            case MENU_UP -> selectedIndex = (selectedIndex - 1 + OPTIONS.length) % OPTIONS.length;
            case MENU_DOWN -> selectedIndex = (selectedIndex + 1) % OPTIONS.length;
            case CONFIRM -> confirm();
            default -> throw new InvalidInputException("Input tidak valid di menu, gunakan atas/bawah dan Enter");
        }
    }

    private void confirm() {
        switch (selectedIndex) {
            // [Bonus] setelah memilih mode, pemain memilih karakter dulu baru masuk permainan
            case 0 -> start(GameMode.SINGLE_PLAYER, false);
            case 1 -> start(GameMode.LOCAL_COOP, false);
            case 2 -> start(GameMode.SINGLE_PLAYER, true);   // Testing Mode: 1 pemain, waktu bebas, 10 nyawa
            case 3 -> toggleHowToPlay();
            case 4 -> engine.quit();
            default -> { }
        }
    }

    private void start(GameMode mode, boolean test) {
        selectedMode = mode;
        engine.setTestMode(test);
        engine.chooseCharacters(mode);
    }

    private void toggleHowToPlay() {
        showingHowToPlay = !showingHowToPlay;
    }

    public int getSelectedIndex() { return selectedIndex; }
    public boolean isShowingHowToPlay() { return showingHowToPlay; }

    @Override
    public GameStateType getType() { return GameStateType.MENU; }
}