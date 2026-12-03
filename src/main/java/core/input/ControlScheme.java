package core.input;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import core.state.InputAction;

/**
 * Pemetaan tombol keyboard ke InputAction untuk satu pemain (B04).
 *
 * <pre>
 * Aksi             Pemain 1 (index 0)   Pemain 2 (index 1)
 * Gerak            W A S D              Panah
 * Pasang bomb      B                    L
 * Pilih Normal     F                    I
 * Pilih Pumped     E                    K
 * Pilih Remote     R                    J
 * Detonate         Q                    H
 * Pause (bersama)  Esc                  Esc
 * </pre>
 *
 * Pemakaian di KeyboardController:
 * <pre>
 * if (keyCode == ControlScheme.PAUSE_KEY) { ...pause...; return; }
 * for (ControlScheme s : schemes) {
 *     s.resolve(keyCode).ifPresent(action -&gt; {
 *         Player p = world.getPlayers().get(s.getPlayerIndex());
 *         queue.offer(buatCommand(action, p));
 *     });
 * }
 * </pre>
 * Esc sengaja TIDAK dipetakan oleh resolve(), supaya di mode co-op satu tekanan
 * Esc tidak terbaca dua kali (sekali per skema).
 *
 * Key code memakai konstanta java.awt.event.KeyEvent (VK_*), sama dengan yang
 * diterima KeyListener Swing.
 */
public final class ControlScheme {

    public static final int PAUSE_KEY = KeyEvent.VK_ESCAPE;

    private final String name;
    private final int playerIndex;
    private final Map<Integer, InputAction> bindings;

    private ControlScheme(String name, int playerIndex, Map<Integer, InputAction> bindings) {
        this.name = name;
        this.playerIndex = playerIndex;
        this.bindings = Collections.unmodifiableMap(bindings);
    }

    public static ControlScheme player1() {
        return new Builder("Pemain 1", 0)
                .bind(KeyEvent.VK_W, InputAction.MOVE_UP)
                .bind(KeyEvent.VK_A, InputAction.MOVE_LEFT)
                .bind(KeyEvent.VK_S, InputAction.MOVE_DOWN)
                .bind(KeyEvent.VK_D, InputAction.MOVE_RIGHT)
                .bind(KeyEvent.VK_B, InputAction.PLACE_BOMB)
                .bind(KeyEvent.VK_F, InputAction.SELECT_NORMAL)
                .bind(KeyEvent.VK_E, InputAction.SELECT_PUMPED)
                .bind(KeyEvent.VK_R, InputAction.SELECT_REMOTE)
                .bind(KeyEvent.VK_Q, InputAction.DETONATE)
                .build();
    }

    public static ControlScheme player2() {
        return new Builder("Pemain 2", 1)
                .bind(KeyEvent.VK_UP, InputAction.MOVE_UP)
                .bind(KeyEvent.VK_LEFT, InputAction.MOVE_LEFT)
                .bind(KeyEvent.VK_DOWN, InputAction.MOVE_DOWN)
                .bind(KeyEvent.VK_RIGHT, InputAction.MOVE_RIGHT)
                .bind(KeyEvent.VK_L, InputAction.PLACE_BOMB)
                .bind(KeyEvent.VK_I, InputAction.SELECT_NORMAL)
                .bind(KeyEvent.VK_K, InputAction.SELECT_PUMPED)
                .bind(KeyEvent.VK_J, InputAction.SELECT_REMOTE)
                .bind(KeyEvent.VK_H, InputAction.DETONATE)
                .build();
    }

    /** Skema untuk mode yang dipilih: 1 skema (SINGLE_PLAYER) atau 2 skema (LOCAL_COOP). */
    public static List<ControlScheme> forPlayers(int playerCount) {
        if (playerCount == 1) {
            return List.of(player1());
        }
        if (playerCount == 2) {
            ControlScheme p1 = player1();
            ControlScheme p2 = player2();
            ensureNoConflict(p1, p2);
            return List.of(p1, p2);
        }
        throw new IllegalArgumentException("Jumlah pemain harus 1 atau 2, bukan " + playerCount);
    }

    /** Pastikan dua skema tidak berbagi tombol dan tidak ada yang memakai tombol Pause. */
    public static void ensureNoConflict(ControlScheme a, ControlScheme b) {
        Set<Integer> overlap = new HashSet<>(a.bindings.keySet());
        overlap.retainAll(b.bindings.keySet());
        if (!overlap.isEmpty()) {
            List<String> names = new ArrayList<>();
            for (int key : overlap) {
                names.add(KeyEvent.getKeyText(key));
            }
            throw new IllegalStateException("Tombol bentrok antara " + a.name + " dan " + b.name + ": " + names);
        }
        if (a.handles(PAUSE_KEY) || b.handles(PAUSE_KEY)) {
            throw new IllegalStateException("Tombol Pause tidak boleh dipakai untuk aksi pemain");
        }
    }

    public static boolean isPauseKey(int keyCode) {
        return keyCode == PAUSE_KEY;
    }

    /**
     * Aksi untuk tombol ini, atau kosong kalau tombol bukan milik pemain ini
     * (milik pemain lain, tombol Pause, atau tidak terpakai).
     */
    public Optional<InputAction> resolve(int keyCode) {
        return Optional.ofNullable(bindings.get(keyCode));
    }

    /** Index pemain pemilik skema ini, 0-based: Pemain 1 = 0, Pemain 2 = 1. */
    public int getPlayerIndex() {
        return playerIndex;
    }

    public String getName() {
        return name;
    }

    public boolean handles(int keyCode) {
        return bindings.containsKey(keyCode);
    }

    public Set<Integer> keys() {
        return bindings.keySet();
    }

    /** Tombol untuk aksi tertentu, misalnya untuk menampilkan "B : Pasang bomb" di HUD. */
    public Optional<Integer> keyFor(InputAction action) {
        for (Map.Entry<Integer, InputAction> e : bindings.entrySet()) {
            if (e.getValue() == action) {
                return Optional.of(e.getKey());
            }
        }
        return Optional.empty();
    }

    /** Baris-baris "W : MOVE_UP" untuk layar How to Play. */
    public List<String> describe() {
        List<String> lines = new ArrayList<>();
        for (Map.Entry<Integer, InputAction> e : bindings.entrySet()) {
            lines.add(KeyEvent.getKeyText(e.getKey()) + " : " + e.getValue());
        }
        lines.add(KeyEvent.getKeyText(PAUSE_KEY) + " : PAUSE");
        return lines;
    }

    /** Builder kecil: tombol ganda atau aksi ganda langsung ketahuan saat skema dibuat. */
    private static final class Builder {
        private final String name;
        private final int playerIndex;
        private final Map<Integer, InputAction> map = new LinkedHashMap<>();
        private final Map<InputAction, Integer> reverse = new EnumMap<>(InputAction.class);

        Builder(String name, int playerIndex) {
            this.name = name;
            this.playerIndex = playerIndex;
        }

        Builder bind(int key, InputAction action) {
            if (map.putIfAbsent(key, action) != null) {
                throw new IllegalStateException(name + ": tombol " + KeyEvent.getKeyText(key) + " dipakai dua kali");
            }
            if (reverse.putIfAbsent(action, key) != null) {
                throw new IllegalStateException(name + ": aksi " + action + " dipetakan dua kali");
            }
            return this;
        }

        ControlScheme build() {
            return new ControlScheme(name, playerIndex, map);
        }
    }
}
