package view;

import core.GameEngine;
import core.state.CharacterSelectState;
import core.state.GameState;
import model.player.PlayerCharacter;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

/**
 * [Bonus kreativitas] Layar pilih karakter. Satu layar untuk dua pemain: kursor P1 merah,
 * kursor P2 perunggu. Karakter yang sudah dikunci satu pemain tidak bisa dipilih pemain lain.
 */
public class CharacterSelectPanel extends JPanel {
    private static final Color P1_COLOR = MenuArt.CRIMSON_LIGHT;
    private static final Color P2_COLOR = new Color(201, 162, 94);
    private static final String[] P_NAME = { "PEMAIN SATU", "PEMAIN DUA" };
    private static final int[] WALK = { 1, 0, 2, 0 };

    // roster: 7 kartu dalam satu baris (ruang 1600 x 1280)
    private static final double CARD_W = 180;
    private static final double CARD_H = 230;
    private static final double CARD_GAP = 18;
    private static final double CARD_Y = 290;

    private final GameEngine engine;
    private final SpriteManager sprites;
    private final MenuArt art;

    public CharacterSelectPanel(GameEngine engine, SpriteManager sprites, MenuArt art) {
        this.engine = engine;
        this.sprites = sprites;
        this.art = art;
        setBackground(MenuArt.INK);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        GameState s = engine.getCurrentState();
        if (!(s instanceof CharacterSelectState cs)) {
            return;
        }
        Graphics2D m = art.begin((Graphics2D) g0, "select");
        m.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        double cx = MenuArt.MOCK_W / 2;
        boolean coop = cs.playerCount() == 2;

        MenuArt.title(m, "PILIH KARAKTER", cx, 120, 84f, true);
        MenuArt.divider(m, cx, 190, 280);
        MenuArt.plain(m, coop ? "Dua pemain memilih bersamaan. Karakter tidak boleh sama."
                              : "Pilih pejuang yang akan menyerbu Benteng Hitam.",
                MenuArt.bodyItalic(36f), MenuArt.MUTED, cx, 240, true);

        drawRoster(m, cs);
        if (coop) {
            drawPreview(m, cs, 0, 140, 640);
            drawPreview(m, cs, 1, 820, 640);
        } else {
            drawPreview(m, cs, 0, 380, 840);
        }

        String msg = engine.getLastMessage();
        if (!msg.isEmpty()) {
            MenuArt.plain(m, msg, MenuArt.bodyItalic(36f), MenuArt.CRIMSON_LIGHT, cx, 1100, true);
        }
        if (coop) {
            MenuArt.footer(m, 1170, "A / D", "P1 pilih", "B", "P1 kunci", "KIRI KANAN", "P2 pilih", "L", "P2 kunci",
                    "ESC", "kembali");
        } else {
            MenuArt.footer(m, 1170, "A / D", "pilih", "ENTER", "kunci", "ESC", "kembali");
        }
        m.dispose();
    }

    private void drawRoster(Graphics2D m, CharacterSelectState cs) {
        PlayerCharacter[] roster = CharacterSelectState.ROSTER;
        double total = roster.length * CARD_W + (roster.length - 1) * CARD_GAP;
        double x0 = (MenuArt.MOCK_W - total) / 2;
        for (int i = 0; i < roster.length; i++) {
            double x = x0 + i * (CARD_W + CARD_GAP);
            boolean p1 = cs.getCursor(0) == i;
            boolean p2 = cs.playerCount() == 2 && cs.getCursor(1) == i;
            boolean taken = (cs.isLocked(0) && p1) || (cs.isLocked(1) && p2);

            MenuArt.panel(m, x, CARD_Y, CARD_W, CARD_H);
            BufferedImage img = sprites.raw(roster[i].getSpriteKey() + "_down_0");
            m.drawImage(img, (int) (x + CARD_W / 2 - 64), (int) (CARD_Y + 22), 128, 128, null);
            MenuArt.plain(m, roster[i].getDisplayName().toUpperCase(), MenuArt.tracked(MenuArt.display(26f), 0.12f),
                    p1 || p2 ? MenuArt.BONE : MenuArt.MUTED, x + CARD_W / 2, CARD_Y + 192, true);

            if (!p1 && !p2) {
                m.setColor(new Color(0, 0, 0, 90));   // kartu yang tidak disorot dibuat redup
                m.fill(new Rectangle2D.Double(x, CARD_Y, CARD_W, CARD_H));
            }
            if (p1) {
                frame(m, x, CARD_Y, P1_COLOR, 0, cs.isLocked(0));
                tag(m, cs.isLocked(0) ? "P1 SIAP" : "P1", x + 10, CARD_Y - 6, P1_COLOR);
            }
            if (p2) {
                frame(m, x, CARD_Y, P2_COLOR, p1 ? 8 : 0, cs.isLocked(1));
                String t = cs.isLocked(1) ? "P2 SIAP" : "P2";
                tag(m, t, x + CARD_W - 10 - tagWidth(m, t), CARD_Y - 6, P2_COLOR);
            }
            if (taken) {
                MenuArt.plain(m, "TERKUNCI", MenuArt.tracked(MenuArt.display(20f), 0.2f), MenuArt.BONE,
                        x + CARD_W / 2, CARD_Y + CARD_H + 26, true);
            }
        }
    }

    private static void frame(Graphics2D m, double x, double y, Color c, double inset, boolean locked) {
        m.setColor(c);
        m.setStroke(new BasicStroke(locked ? 7f : 4f));
        m.draw(new Rectangle2D.Double(x + inset - 4, y + inset - 4, CARD_W - 2 * inset + 8, CARD_H - 2 * inset + 8));
        m.setStroke(new BasicStroke(1f));
    }

    private static final Font TAG_FONT = MenuArt.tracked(MenuArt.displayHeavy(22f), 0.1f);

    private static double tagWidth(Graphics2D m, String text) {
        return MenuArt.width(m, text, TAG_FONT) + 20;
    }

    private static void tag(Graphics2D m, String text, double x, double cy, Color c) {
        double w = tagWidth(m, text);
        m.setColor(c);
        m.fill(new Rectangle2D.Double(x, cy - 18, w, 36));
        MenuArt.plain(m, text, TAG_FONT, MenuArt.INK, x + w / 2, cy, true);
    }

    /** Panel besar: sprite berjalan, nama, julukan, dan status kunci. */
    private void drawPreview(Graphics2D m, CharacterSelectState cs, int player, double x, double w) {
        double y = 590;
        double h = 450;
        Color c = player == 0 ? P1_COLOR : P2_COLOR;
        PlayerCharacter pc = CharacterSelectState.ROSTER[cs.getCursor(player)];
        boolean locked = cs.isLocked(player);

        MenuArt.panel(m, x, y, w, h);
        m.setColor(c);
        m.fill(MenuArt.diamond(x + 50, y + 52, 9));
        MenuArt.plain(m, cs.playerCount() == 2 ? P_NAME[player] : "PEMAIN", MenuArt.tracked(MenuArt.displayHeavy(30f), 0.18f),
                MenuArt.BONE, x + 74, y + 52, false);

        // sprite: diam saat memilih, berjalan saat sudah dikunci
        int step = locked ? WALK[(int) ((System.currentTimeMillis() / 140) % WALK.length)] : 0;
        BufferedImage img = sprites.raw(pc.getSpriteKey() + "_down_" + step);
        double size = w > 700 ? 288 : 256;
        m.drawImage(img, (int) (x + 24), (int) (y + h - size - 18), (int) size, (int) size, null);

        double tx = x + size + 30;
        MenuArt.plain(m, pc.getDisplayName().toUpperCase(), MenuArt.displayHeavy(w > 700 ? 76f : 58f), MenuArt.BONE, tx, y + 190, false);
        MenuArt.plain(m, pc.getTitle(), MenuArt.bodyItalic(34f), MenuArt.MUTED, tx, y + 250, false);
        if (locked) {
            m.setColor(c);
            m.fill(MenuArt.diamond(tx + 10, y + 340, 10));
            MenuArt.plain(m, w > 700 ? "SIAP BERTEMPUR" : "SIAP", MenuArt.tracked(MenuArt.display(28f), 0.18f), c, tx + 32, y + 340, false);
            MenuArt.plain(m, "tekan lagi untuk batal", MenuArt.bodyItalic(28f), MenuArt.FAINT, tx, y + 386, false);
        } else {
            String key = cs.playerCount() == 1 ? "ENTER" : player == 0 ? "B" : "L";
            double kx = tx;
            Font f = MenuArt.body(30f);
            MenuArt.plain(m, "Tekan", f, MenuArt.MUTED, kx, y + 340, false);
            kx += MenuArt.width(m, "Tekan ", f);
            kx += MenuArt.keycap(m, key, kx, y + 340) + 10;
            MenuArt.plain(m, "untuk memilih", f, MenuArt.MUTED, kx, y + 340, false);
        }
    }
}
