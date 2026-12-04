package core;

import core.input.Command;
import core.loop.GameLoopManager;
import core.state.CharacterSelectState;
import core.state.GameMode;
import core.state.GameState;
import core.state.GameStateType;
import core.state.InputAction;
import core.state.LoseState;
import core.state.MenuState;
import core.state.PausedState;
import core.state.PlayingState;
import core.state.WinState;
import exception.InvalidInputException;
import exception.MapLoadException;
import java.nio.file.Path;
import model.map.GameConfig;
import model.map.GameMap;
import model.map.MapLoader;
import model.player.Player;
import model.player.PlayerCharacter;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class GameEngine {
    private static final Path CONFIG_PATH = Path.of("config", "game.properties");

    private GameState currentState;
    private volatile GameWorld world = new GameWorld();
    private final BlockingQueue<Command> commandQueue = new LinkedBlockingQueue<>();
    private final ScoreManager scoreManager = new ScoreManager();
    private final GameTimer timer = new GameTimer();
    private final GameLoopManager loopManager = new GameLoopManager(this);
    private GameMode mode = GameMode.SINGLE_PLAYER;
    public static final int TEST_LIVES = 10;
    private volatile boolean testMode;
    private volatile boolean running = true;
    private volatile String lastMessage = "";
    private final PlayerCharacter[] characters = { PlayerCharacter.KRATOS, PlayerCharacter.ATREUS };

    public GameEngine() {
        changeState(new MenuState(this));
    }

    public synchronized void changeState(GameState next) {
        if (currentState != null) {
            currentState.exit();
        }
        currentState = next;
        currentState.enter();
    }

    public synchronized void handleInput(InputAction a) {
        lastMessage = "";
        try {
            currentState.handleInput(a);
        } catch (InvalidInputException e) {
            lastMessage = e.getMessage();
        }
    }
    public synchronized void handlePlayerInput(int player, InputAction a) {
        lastMessage = "";
        try {
            currentState.handlePlayerInput(player, a);
        } catch (InvalidInputException e) {
            lastMessage = e.getMessage();
        }
    }

    public void showMessage(String msg) {
        lastMessage = msg;
    }

    public synchronized void update(double dt) {
        currentState.update(dt);
    }

    public synchronized void chooseCharacters(GameMode mode) {
        changeState(new CharacterSelectState(this, mode));
    }

    public synchronized void setCharacters(PlayerCharacter p1, PlayerCharacter p2) {
        characters[0] = p1;
        characters[1] = p2;
    }

    public PlayerCharacter getCharacter(int playerId) {
        return characters[playerId == 2 ? 1 : 0];
    }

    public synchronized void startNewGame(GameMode mode) {
        GameWorld fresh;
        try {
            fresh = WorldFactory.create(loadMap(), mode);
        } catch (MapLoadException e) {
            showMessage(e.getMessage());
            return;
        }
        if (testMode) {
            fresh.getPlayers().forEach(p -> p.setStartingLives(TEST_LIVES));
        }
        this.mode = mode;
        scoreManager.reset();
        timer.reset();
        timer.setUnlimited(testMode);
        commandQueue.clear();
        world = fresh;
        changeState(new PlayingState(this));
        loopManager.startAll();
    }

    private GameMap loadMap() throws MapLoadException {
        GameConfig config = GameConfig.load(CONFIG_PATH);
        return new MapLoader().loadMap(config.getMapPath(), config);
    }

    public void submitCommand(Command c) {
        commandQueue.offer(c);
    }

    public Command pollCommand() {
        return commandQueue.poll();
    }

    public synchronized void pause()      { changeState(new PausedState(this)); }
    public synchronized void resume()     { changeState(new PlayingState(this)); }
    public synchronized void restart()    { startNewGame(mode); }
    public synchronized void backToMenu() { changeState(new MenuState(this)); }

    public synchronized void checkGameOver() {
        if (isLose()) {
            changeState(new LoseState(this));
        } else if (isWin()) {
            scoreManager.applyWinBonus(totalLives(), timer.getRemaining());
            changeState(new WinState(this));
        }
    }

    private boolean isLose() {
        return timer.isTimeUp() || world.allPlayersDead();
    }

    private boolean isWin() {
        GameMap map = world.getCurrentMap();
        return map != null && world.allEnemiesDefeated()
                && world.getAlivePlayers().stream().anyMatch(p -> map.isExit(p.getPosition()));
    }

    private int totalLives() {
        return world.getAlivePlayers().stream().mapToInt(Player::getLives).sum();
    }

    public void quit() {
        running = false;
        loopManager.shutdown();
    }

    public synchronized GameStateType getStateType() { return currentState.getType(); }
    public synchronized GameState getCurrentState()  { return currentState; }
    public GameWorld getWorld()                      { return world; }
    public GameMode getMode()                        { return mode; }
    public boolean isTestMode()                      { return testMode; }
    public void setTestMode(boolean testMode)        { this.testMode = testMode; }
    public ScoreManager getScoreManager()            { return scoreManager; }
    public GameTimer getTimer()                      { return timer; }
    public boolean isRunning()                       { return running; }
    public String getLastMessage()                   { return lastMessage; }
}