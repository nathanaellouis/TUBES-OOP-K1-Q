package view;

import core.GameEngine;
import model.player.Player;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.awt.RenderingHints;
import java.util.List;

/** Bar atas: waktu, skor, lalu nyawa dan bomb terpilih tiap pemain (F08.1 #4, F02.3 #3, B04). */
public class HudPanel extends JPanel {
    public static final int HEIGHT = 56;
    private static final Color HUD_BG = new Color(32, 35, 44);
    private static final int ICON = 28;   // ukuran ikon bomb di HUD
    private static final int HEART = 18;  // ukuran ikon nyawa (assets/hud_heart.png)
    private Image heart;                  // dibuat sekali saat pertama dipakai

    private final GameEngine engine;
    private final SpriteManager sprites;

    public HudPanel(GameEngine engine, SpriteManager sprites) {
        this.engine = engine;
        this.sprites = sprites;
        setPreferredSize(new Dimension(GameWindow.WIDTH, HEIGHT));
        setBackground(HUD_BG);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0;
        GameWindow.smooth(g);

        int sec = engine.getTimer().getRemaining();
        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 20));
        g.setColor(sec <= 30 ? GameWindow.DANGER : GameWindow.TEXT); // merah saat waktu menipis
        String time = String.format("%d:%02d", sec / 60, sec % 60);
        if (engine.getTimer().isUnlimited()) {
            g.setColor(GameWindow.ACCENT);
            time = "TESTING";                    // Testing Mode: waktu tidak dibatasi
        }
        g.drawString(time, 16, 35);

        g.setColor(GameWindow.ACCENT);
        int scoreX = Math.max(110, 16 + g.getFontMetrics().stringWidth(time) + 28);
        g.drawString("Skor " + engine.getScoreManager().getScore(), scoreX, 35);

        int x = GameWindow.WIDTH - 16;
        List<Player> players = engine.getWorld().getPlayers();
        for (int i = players.size() - 1; i >= 0; i--) {   // gambar dari kanan
            x = drawPlayerStatus(g, players.get(i), x);
            x -= 24;
        }
    }

    /**
     * [B04] Satu blok status pemain, dari kanan ke kiri: nyawa, ikon bomb terpilih, label "P1".
     * Mengembalikan posisi x paling kiri.
     */
    private int drawPlayerStatus(Graphics2D g, Player p, int rightX) {
        // Nyawa: ikon hati pixel (kotak merah kalau gambar hatinya tidak ada)
        int gap = 2;
        int lives = p.getLives();
        int x = rightX - lives * (HEART + gap);
        Image icon = heartIcon();
        g.setColor(GameWindow.DANGER);
        for (int i = 0; i < lives; i++) {
            int hx = x + i * (HEART + gap);
            if (icon != null) {
                g.drawImage(icon, hx, (HEIGHT - HEART) / 2, null);
            } else {
                g.fillRoundRect(hx + 3, 22, 12, 12, 4, 4);
            }
        }

        // F02.3 #3: ikon jenis bomb yang sedang dipilih
        x -= ICON + 8;
        String key = "bomb_" + p.getSelectedBomb().name().toLowerCase(); // bomb_normal / bomb_pumped / bomb_remote
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(sprites.get(key), x, (HEIGHT - ICON) / 2, ICON, ICON, null);

        // Label pemain
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        g.setColor(p.isAlive() ? GameWindow.TEXT : GameWindow.DIM);
        String label = "P" + p.getPlayerId();
        int w = g.getFontMetrics().stringWidth(label);
        x -= w + 6;
        g.drawString(label, x, 34);
        return x;
    }

    private Image heartIcon() {
        if (heart == null && sprites.has("hud_heart")) {
            // diperkecil bertahap (64 -> 36 -> 18) supaya detail pixel tidak hilang seperti saat langsung diperkecil
            Image src = sprites.raw("hud_heart");
            for (int size : new int[] { HEART * 2, HEART }) {
                BufferedImage step = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
                Graphics2D sg = step.createGraphics();
                sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                sg.drawImage(src, 0, 0, size, size, null);
                sg.dispose();
                src = step;
            }
            heart = src;
        }
        return heart;
    }
}
