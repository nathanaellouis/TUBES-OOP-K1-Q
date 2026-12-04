package view;

import core.state.GameStateType;

import javax.swing.JPanel;
import java.awt.Graphics;
import java.awt.Graphics2D;

/** Layar akhir: WIN atau LOSE beserta skor akhir (F09.4, F08.1 #6). */
public class GameOverPanel extends JPanel {
    private final MenuArt art;
    private GameStateType result = GameStateType.LOSE;
    private int finalScore = 0;

    public GameOverPanel(MenuArt art) {
        this.art = art;
        setBackground(MenuArt.INK);
    }

    public void showResult(GameStateType t, int score) {
        this.result = t;
        this.finalScore = score;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        boolean win = result == GameStateType.WIN;
        double cx = MenuArt.MOCK_W / 2;

        Graphics2D m = art.begin((Graphics2D) g0, "over");
        MenuArt.title(m, win ? "MENANG" : "KALAH", cx, 370, 160f, win);
        MenuArt.plain(m, win ? "Benteng Hitam telah ditaklukkan." : "Kau gugur di Benteng Hitam.",
                MenuArt.bodyItalic(44f), MenuArt.MUTED, cx, 480, true);
        MenuArt.divider(m, cx, 565, 300);

        MenuArt.plain(m, "SKOR AKHIR", MenuArt.tracked(MenuArt.display(30f), 0.3f), MenuArt.MUTED, cx, 660, true);
        MenuArt.plain(m, String.valueOf(finalScore), MenuArt.displayHeavy(150f), MenuArt.BONE, cx, 790, true);

        MenuArt.footer(m, 1170, "ENTER", "main lagi", "ESC", "menu utama");
        m.dispose();
    }
}
