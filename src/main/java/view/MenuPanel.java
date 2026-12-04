package view;

import core.GameEngine;
import core.state.GameState;
import core.state.MenuState;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * Layar menu utama dan How to Play (F09.1). Semua digambar dari kode lewat {@link MenuArt};
 * koordinat memakai ruang 1600 x 1280.
 */
public class MenuPanel extends JPanel {
    private static final double FIRST_ITEM_Y = 640;
    private static final double ITEM_GAP = 100;

    // How to Play
    private static final double CARD_Y = 470;
    private static final double CARD_W = 640;
    private static final double CARD_H = 380;
    private static final double CARD_LEFT_X = 140;
    private static final double CARD_RIGHT_X = 820;
    private static final double ROW_GAP = 64;

    /** Tombol satu pemain di kartu How to Play (sesuai ControlScheme). */
    private record Controls(String name, String[] move, String place, String[] select, String detonate) { }

    private static final Controls P1 = new Controls("PEMAIN SATU",
            new String[] { "W", "A", "S", "D" }, "B", new String[] { "F", "E", "R" }, "Q");
    private static final Controls P2 = new Controls("PEMAIN DUA",
            new String[] { "UP", "LEFT", "DOWN", "RIGHT" }, "L", new String[] { "I", "K", "J" }, "H");
    private static final String[] BOMBS = { "bomb_normal", "bomb_pumped", "bomb_remote" };

    private final GameEngine engine;
    private final SpriteManager sprites;
    private final MenuArt art;
    private final List<String> options = List.of(MenuState.OPTIONS);

    public MenuPanel(GameEngine engine, SpriteManager sprites, MenuArt art) {
        this.engine = engine;
        this.sprites = sprites;
        this.art = art;
        setBackground(MenuArt.INK);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        GameState s = engine.getCurrentState();
        if (!(s instanceof MenuState menu)) {
            return;
        }
        Graphics2D m = art.begin((Graphics2D) g0, "menu");
        if (menu.isShowingHowToPlay()) {
            drawHowToPlay(m);
        } else {
            drawMenu(m, menu.getSelectedIndex());
        }
        String msg = engine.getLastMessage();
        if (!msg.isEmpty()) {
            MenuArt.plain(m, msg, MenuArt.bodyItalic(36f), MenuArt.CRIMSON_LIGHT, MenuArt.MOCK_W / 2, 1080, true);
        }
        m.dispose();
    }

    private void drawMenu(Graphics2D m, int selected) {
        double cx = MenuArt.MOCK_W / 2;
        MenuArt.title(m, "NANGOR BLAST", cx, 300, 128f, true);
        MenuArt.divider(m, cx, 410, 340);
        MenuArt.plain(m, "MAP E  ·  BLACK FORTRESS", MenuArt.tracked(MenuArt.display(30f), 0.25f),
                MenuArt.MUTED, cx, 470, true);

        for (int i = 0; i < options.size(); i++) {
            art.item(m, label(options.get(i)), cx, FIRST_ITEM_Y + i * ITEM_GAP, i == selected, null);
        }
        MenuArt.footer(m, 1170, "W / S", "pilih", "ENTER", "konfirmasi");
    }

    /**
     * Teks tampilan pilihan menu. Angka di huruf Cinzel mirip huruf I, jadi "(1 Pemain)" dan
     * "(2 Pemain)" ditampilkan sebagai SOLO dan CO-OP. Urutan dan logika pilihan tidak berubah.
     */
    private static String label(String option) {
        if (option.contains("1")) {
            return "Start Game \u00B7 Solo";
        }
        if (option.contains("2")) {
            return "Start Game \u00B7 Co-op";
        }
        return option;
    }

    // ------------------------------------------------------------------ How to Play

    private void drawHowToPlay(Graphics2D m) {
        double cx = MenuArt.MOCK_W / 2;
        MenuArt.title(m, "HOW TO PLAY", cx, 160, 92f, true);
        MenuArt.divider(m, cx, 240, 300);

        MenuArt.plain(m, "TUJUAN", MenuArt.tracked(MenuArt.display(28f), 0.25f), MenuArt.CRIMSON_LIGHT, cx, 300, true);
        Font body = MenuArt.body(38f);
        MenuArt.plain(m, "Kalahkan semua musuh dan kedua boss, Cerberus lalu Altair,", body, MenuArt.BONE, cx, 352, true);
        MenuArt.plain(m, "kemudian capai pintu keluar sebelum waktu 300 detik habis.", body, MenuArt.BONE, cx, 400, true);

        drawPlayerCard(m, P1, CARD_LEFT_X);
        drawPlayerCard(m, P2, CARD_RIGHT_X);

        Font tip = MenuArt.body(34f);
        tip(m, "switch_idle", "Switch: Gate terbuka, Laser mati 6 detik", tip, CARD_LEFT_X, 918);
        tip(m, "exit_open", "Exit terbuka saat semua musuh kalah", tip, CARD_RIGHT_X, 918);
        double kx = CARD_LEFT_X + 4;
        kx += MenuArt.keycap(m, "ESC", kx, 990) + 18;
        MenuArt.plain(m, "Pause permainan", tip, MenuArt.MUTED, kx + 4, 990, false);
        tip(m, "powerup_heart", "Skor: musuh, sisa nyawa, sisa waktu", tip, CARD_RIGHT_X, 990);

        MenuArt.footer(m, 1170, "ENTER / ESC", "kembali ke menu");
    }

    private void drawPlayerCard(Graphics2D m, Controls c, double x) {
        double y = CARD_Y;
        MenuArt.panel(m, x, y, CARD_W, CARD_H);

        m.setColor(MenuArt.CRIMSON);
        m.fill(MenuArt.diamond(x + 50, y + 56, 9));
        MenuArt.plain(m, c.name(), MenuArt.tracked(MenuArt.displayHeavy(34f), 0.18f), MenuArt.BONE, x + 76, y + 56, false);
        m.setColor(new Color(MenuArt.BRONZE.getRed(), MenuArt.BRONZE.getGreen(), MenuArt.BRONZE.getBlue(), 120));
        m.setStroke(new BasicStroke(1.5f));
        m.draw(new Line2D.Double(x + 36, y + 98, x + CARD_W - 36, y + 98));
        m.setStroke(new BasicStroke(1f));

        Font label = MenuArt.body(34f);
        double keys = x + 300;
        double row = y + 148;
        MenuArt.plain(m, "Gerak", label, MenuArt.MUTED, x + 40, row, false);
        double kx = keys;
        for (String k : c.move()) {
            kx += key(m, k, kx, row) + 10;
        }

        row += ROW_GAP;
        MenuArt.plain(m, "Pasang bomb", label, MenuArt.MUTED, x + 40, row, false);
        MenuArt.keycap(m, c.place(), keys, row);

        row += ROW_GAP;
        MenuArt.plain(m, "Pilih bomb", label, MenuArt.MUTED, x + 40, row, false);
        kx = keys;
        for (int i = 0; i < c.select().length; i++) {
            kx += MenuArt.keycap(m, c.select()[i], kx, row) + 4;
            m.drawImage(sprites.get(BOMBS[i]), (int) kx, (int) (row - 22), 44, 44, null);
            kx += 56;
        }

        row += ROW_GAP;
        MenuArt.plain(m, "Ledakkan Remote", label, MenuArt.MUTED, x + 40, row, false);
        MenuArt.keycap(m, c.detonate(), keys, row);
    }

    /** Tombol huruf biasa, atau tombol panah (UP/DOWN/LEFT/RIGHT) bergambar segitiga. */
    private static double key(Graphics2D m, String label, double x, double cy) {
        boolean arrow = label.equals("UP") || label.equals("DOWN") || label.equals("LEFT") || label.equals("RIGHT");
        if (!arrow) {
            return MenuArt.keycap(m, label, x, cy);
        }
        double w = 46, h = 46;
        Rectangle2D r = new Rectangle2D.Double(x, cy - h / 2, w, h);
        m.setColor(new Color(30, 26, 23));
        m.fill(r);
        m.setColor(new Color(MenuArt.BRONZE.getRed(), MenuArt.BRONZE.getGreen(), MenuArt.BRONZE.getBlue(), 200));
        m.setStroke(new BasicStroke(2f));
        m.draw(r);
        m.setStroke(new BasicStroke(1f));
        double ax = x + w / 2;
        int s = 10;
        int[][] pts = switch (label) {
            case "UP" -> new int[][] { { 0, -s }, { s, s - 3 }, { -s, s - 3 } };
            case "DOWN" -> new int[][] { { 0, s }, { s, -s + 3 }, { -s, -s + 3 } };
            case "LEFT" -> new int[][] { { -s, 0 }, { s - 3, -s }, { s - 3, s } };
            default -> new int[][] { { s, 0 }, { -s + 3, -s }, { -s + 3, s } };
        };
        Polygon p = new Polygon();
        for (int[] pt : pts) {
            p.addPoint((int) Math.round(ax + pt[0]), (int) Math.round(cy + pt[1]));
        }
        m.setColor(MenuArt.BONE);
        m.fill(p);
        return w;
    }

    /** Satu tips: ikon sprite lalu teks. */
    private void tip(Graphics2D m, String sprite, String text, Font font, double x, double cy) {
        m.drawImage(sprites.get(sprite), (int) x, (int) (cy - 24), 48, 48, null);
        MenuArt.plain(m, text, font, MenuArt.MUTED, x + 66, cy, false);
    }
}
