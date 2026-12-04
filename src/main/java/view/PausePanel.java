package view;

import core.GameEngine;
import core.state.GameState;
import core.state.PausedState;

import javax.swing.JPanel;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.List;

/** Layar pause (F09.5): Resume, Restart, Menu Utama. */
public class PausePanel extends JPanel {
    private static final double FIRST_ITEM_Y = 610;
    private static final double ITEM_GAP = 100;

    private final GameEngine engine;
    private final MenuArt art;
    private final List<String> options = List.of(PausedState.OPTIONS);

    public PausePanel(GameEngine engine, MenuArt art) {
        this.engine = engine;
        this.art = art;
        setBackground(MenuArt.INK);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        GameState s = engine.getCurrentState();
        int selected = (s instanceof PausedState p) ? p.getSelectedIndex() : 0;
        double cx = MenuArt.MOCK_W / 2;

        Graphics2D m = art.begin((Graphics2D) g0, "pause");
        MenuArt.panel(m, cx - 380, 250, 760, 680);
        MenuArt.title(m, "PAUSED", cx, 380, 104f, true);
        MenuArt.divider(m, cx, 470, 240);
        for (int i = 0; i < options.size(); i++) {
            art.item(m, options.get(i), cx, FIRST_ITEM_Y + i * ITEM_GAP, i == selected, null);
        }
        MenuArt.footer(m, 1170, "W / S", "pilih", "ENTER", "konfirmasi", "ESC", "lanjut main");
        m.dispose();
    }
}
