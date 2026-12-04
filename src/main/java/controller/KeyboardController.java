package controller;

import core.GameEngine;
import core.input.Command;
import core.input.ControlScheme;
import core.input.DetonateCommand;
import core.input.MoveCommand;
import core.input.PlaceBombCommand;
import core.input.SelectBombCommand;
import core.state.CharacterSelectState;
import core.state.GameMode;
import core.state.GameStateType;
import core.state.MenuState;
import core.state.InputAction;
import model.common.Direction;
import model.player.BombType;
import model.player.Player;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import javax.swing.Timer;

public class KeyboardController implements KeyListener {
    private final GameEngine engine;
    private final List<ControlScheme> schemes = List.of(ControlScheme.player1(), ControlScheme.player2());
    private static final Set<InputAction> MOVES =
            EnumSet.of(InputAction.MOVE_UP, InputAction.MOVE_DOWN, InputAction.MOVE_LEFT, InputAction.MOVE_RIGHT);

    private final Set<Integer> heldMoves = new LinkedHashSet<>();

    public KeyboardController(GameEngine engine) {
        this.engine = engine;
        new Timer(16, e -> repeatHeldMoves()).start();
    }

    private void repeatHeldMoves() {
        if (engine.getStateType() != GameStateType.PLAYING) {
            heldMoves.clear();
            return;
        }
        List<Integer> latestFirst = new ArrayList<>(heldMoves);
        Collections.reverse(latestFirst);
        latestFirst.forEach(this::handleGameplayKey);
    }

    public void releaseAll() {
        heldMoves.clear();
    }

    private boolean isMoveKey(int key) {
        return schemes.stream().anyMatch(s -> s.resolve(key).filter(MOVES::contains).isPresent());
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int key = e.getKeyCode();
        GameStateType state = engine.getStateType();

        if (state == GameStateType.PLAYING) {
            if (isMoveKey(key)) {
                heldMoves.remove(key);
                heldMoves.add(key);
            }
            handleGameplayKey(key);
            return;
        }

        if (state == GameStateType.CHARACTER_SELECT) {
            handleCharacterSelectKey(key);
            return;
        }

        Optional<InputAction> action = toMenuAction(key);
        if (action.isPresent()) {
            engine.handleInput(action.get());
        } else if (state == GameStateType.MENU) {
            boolean howToPlay = engine.getCurrentState() instanceof MenuState m && m.isShowingHowToPlay();
            engine.showMessage(howToPlay ? "Tekan Enter atau Esc untuk kembali ke menu"
                                         : "Tombol tidak dikenal, gunakan Atas/Bawah dan Enter");
        }
    }

    private void handleCharacterSelectKey(int key) {
        if (key == KeyEvent.VK_ESCAPE) {
            engine.handleInput(InputAction.BACK);
            return;
        }
        if (key == KeyEvent.VK_ENTER || key == KeyEvent.VK_SPACE) {
            engine.handleInput(InputAction.CONFIRM);
            return;
        }
        boolean solo = !(engine.getCurrentState() instanceof CharacterSelectState cs)
                || cs.getMode() == GameMode.SINGLE_PLAYER;
        for (ControlScheme scheme : schemes) {
            Optional<InputAction> action = scheme.resolve(key);
            if (action.isPresent()) {
                engine.handlePlayerInput(solo ? 0 : scheme.getPlayerIndex(), action.get());
                return;
            }
        }
        engine.showMessage(solo ? "Gunakan A/D atau Kiri/Kanan, lalu Enter untuk memilih"
                                : "P1: A/D lalu B   \u00B7   P2: Kiri/Kanan lalu L");
    }

    private void handleGameplayKey(int key) {
        if (key == ControlScheme.PAUSE_KEY) {
            engine.handleInput(InputAction.PAUSE);
            return;
        }
        List<Player> players = engine.getWorld().getPlayers();
        for (ControlScheme scheme : schemes) {
            Optional<InputAction> action = scheme.resolve(key);
            if (action.isEmpty()) continue;

            int index = engine.getMode() == GameMode.SINGLE_PLAYER ? 0 : scheme.getPlayerIndex();
            if (index >= players.size()) return;

            Player p = players.get(index);
            if (!p.isAlive()) return;

            toCommand(action.get(), p).ifPresent(engine::submitCommand);
            return;
        }
    }

    private Optional<Command> toCommand(InputAction a, Player p) {
        return switch (a) {
            case MOVE_UP -> Optional.of(new MoveCommand(p, Direction.UP));
            case MOVE_DOWN -> Optional.of(new MoveCommand(p, Direction.DOWN));
            case MOVE_LEFT -> Optional.of(new MoveCommand(p, Direction.LEFT));
            case MOVE_RIGHT -> Optional.of(new MoveCommand(p, Direction.RIGHT));
            case PLACE_BOMB -> Optional.of(new PlaceBombCommand(p));
            case SELECT_NORMAL -> Optional.of(new SelectBombCommand(p, BombType.NORMAL));
            case SELECT_PUMPED -> Optional.of(new SelectBombCommand(p, BombType.PUMPED));
            case SELECT_REMOTE -> Optional.of(new SelectBombCommand(p, BombType.REMOTE));
            case DETONATE -> Optional.of(new DetonateCommand(p));
            default -> Optional.empty();
        };
    }

    private Optional<InputAction> toMenuAction(int key) {
        return switch (key) {
            case KeyEvent.VK_UP, KeyEvent.VK_W -> Optional.of(InputAction.MENU_UP);
            case KeyEvent.VK_DOWN, KeyEvent.VK_S -> Optional.of(InputAction.MENU_DOWN);
            case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> Optional.of(InputAction.CONFIRM);
            case KeyEvent.VK_ESCAPE -> Optional.of(InputAction.BACK);
            default -> Optional.empty();
        };
    }

    @Override public void keyTyped(KeyEvent e) { }
    @Override public void keyReleased(KeyEvent e) { heldMoves.remove(e.getKeyCode()); }
}