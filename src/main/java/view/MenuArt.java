package view;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Random;

/**
 * Gaya visual layar non-permainan (menu, How to Play, pause, menang, kalah).
 *
 * Tema: benteng batu kuno ala mitologi perang. Warna sengaja diredam (batu gelap, putih tulang,
 * merah darah, perunggu kusam) dan tanpa gradasi emas atau efek mencolok. Huruf judul memakai
 * Cinzel (gaya pahatan Romawi), teks isi memakai EB Garamond. Keduanya berlisensi SIL OFL dan
 * dimuat dari assets/fonts/; kalau tidak ada, dipakai font serif bawaan sistem.
 *
 * Semua posisi memakai koordinat 1600 x 1280, lalu diskalakan ke jendela lewat {@link #begin}.
 */
final class MenuArt {
    static final double MOCK_W = 1600;
    static final double MOCK_H = 1280;

    // Palet
    static final Color INK = new Color(13, 12, 11);
    static final Color BONE = new Color(233, 224, 207);
    static final Color MUTED = new Color(150, 140, 126);
    static final Color FAINT = new Color(110, 101, 90);
    static final Color CRIMSON = new Color(170, 36, 30);
    static final Color CRIMSON_LIGHT = new Color(206, 70, 58);
    static final Color BRONZE = new Color(132, 102, 64);
    static final Color PANEL = new Color(20, 18, 16, 225);

    // Nama lama tetap ada supaya kode lain yang memakainya tidak rusak.
    static final Color CREAM = BONE;
    static final Color ORANGE = CRIMSON_LIGHT;
    static final Color FOOTER = MUTED;

    private static final Font DISPLAY = load("Cinzel-SemiBold.ttf", Font.SERIF, Font.BOLD);
    private static final Font DISPLAY_HEAVY = load("Cinzel-Black.ttf", Font.SERIF, Font.BOLD);
    private static final Font BODY = load("EBGaramond-Regular.ttf", Font.SERIF, Font.PLAIN);
    private static final Font BODY_ITALIC = load("EBGaramond-Italic.ttf", Font.SERIF, Font.ITALIC);

    /** Latar batu yang sudah digambar, disimpan per ukuran piksel layar. */
    private BufferedImage backdrop;

    MenuArt() {
    }

    // ------------------------------------------------------------------ latar

    /**
     * Gambar latar (batu, vignette, bingkai, bara), lalu kembalikan Graphics berkoordinat
     * 1600 x 1280. Graphics hasilnya wajib di-dispose. Parameter name tidak lagi dipakai,
     * semua layar berbagi satu latar.
     */
    Graphics2D begin(Graphics2D g, String name) {
        double ds = Math.max(1, g.getTransform().getScaleX());
        int w = (int) Math.round(GameWindow.WIDTH * ds);
        int h = (int) Math.round(GameWindow.HEIGHT * ds);
        if (backdrop == null || backdrop.getWidth() != w || backdrop.getHeight() != h) {
            backdrop = renderBackdrop(w, h);
        }
        g.drawImage(backdrop, 0, 0, GameWindow.WIDTH, GameWindow.HEIGHT, null);

        Graphics2D m = (Graphics2D) g.create();
        m.scale(GameWindow.WIDTH / MOCK_W, GameWindow.HEIGHT / MOCK_H);
        m.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        m.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        m.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        m.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        m.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        embers(m);
        return m;
    }

    /** Dinding batu gelap: noise halus, sambungan balok samar, vignette, dan bingkai perunggu tipis. */
    private static BufferedImage renderBackdrop(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Random rng = new Random(7);

        // Noise kasar (diinterpolasi) + noise halus, supaya terasa seperti batu, bukan warna rata.
        int gw = 48, gh = 40;
        double[][] coarse = new double[gh + 1][gw + 1];
        for (double[] row : coarse) {
            for (int i = 0; i < row.length; i++) {
                row[i] = rng.nextDouble();
            }
        }
        for (int y = 0; y < h; y++) {
            double fy = (double) y / h * gh;
            int y0 = (int) fy;
            double ty = fy - y0;
            for (int x = 0; x < w; x++) {
                double fx = (double) x / w * gw;
                int x0 = (int) fx;
                double tx = fx - x0;
                double n = lerp(lerp(coarse[y0][x0], coarse[y0][x0 + 1], tx),
                        lerp(coarse[y0 + 1][x0], coarse[y0 + 1][x0 + 1], tx), ty);
                double v = 15 + n * 9 + rng.nextDouble() * 4;
                int r = (int) (v + 2), gr = (int) (v + 1), b = (int) v;
                img.setRGB(x, y, (r << 16) | (gr << 8) | b);
            }
        }

        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.scale(w / MOCK_W, h / MOCK_H);

        // Sambungan balok batu, sangat samar.
        g.setColor(new Color(0, 0, 0, 55));
        g.setStroke(new BasicStroke(3f));
        double rowH = 160;
        for (int row = 0; row * rowH < MOCK_H; row++) {
            double y = row * rowH;
            g.draw(new Line2D.Double(0, y, MOCK_W, y));
            double offset = (row % 2) * 210;
            for (double x = offset; x < MOCK_W; x += 420) {
                g.draw(new Line2D.Double(x, y, x, y + rowH));
            }
        }

        // Vignette: tengah sedikit terang, tepi gelap.
        float[] stops = { 0f, 0.55f, 1f };
        Color[] colors = { new Color(0, 0, 0, 0), new Color(0, 0, 0, 90), new Color(0, 0, 0, 215) };
        g.setPaint(new RadialGradientPaint(new Point2D.Double(MOCK_W / 2, MOCK_H * 0.42), (float) (MOCK_W * 0.72),
                stops, colors, MultipleGradientPaint.CycleMethod.NO_CYCLE));
        g.fill(new Rectangle2D.Double(0, 0, MOCK_W, MOCK_H));

        // Cahaya bara samar dari bawah.
        float[] s2 = { 0f, 1f };
        Color[] c2 = { new Color(120, 30, 18, 60), new Color(120, 30, 18, 0) };
        g.setPaint(new RadialGradientPaint(new Point2D.Double(MOCK_W / 2, MOCK_H + 120), 760f, s2, c2,
                MultipleGradientPaint.CycleMethod.NO_CYCLE));
        g.fill(new Rectangle2D.Double(0, 0, MOCK_W, MOCK_H));

        frame(g);
        g.dispose();
        return img;
    }

    /** Bingkai garis ganda perunggu dengan ornamen belah ketupat di sudut. */
    private static void frame(Graphics2D g) {
        Color line = new Color(BRONZE.getRed(), BRONZE.getGreen(), BRONZE.getBlue(), 150);
        Color lineFaint = new Color(BRONZE.getRed(), BRONZE.getGreen(), BRONZE.getBlue(), 70);
        double o = 44, i = 58;
        g.setStroke(new BasicStroke(2f));
        g.setColor(line);
        g.draw(new Rectangle2D.Double(o, o, MOCK_W - 2 * o, MOCK_H - 2 * o));
        g.setColor(lineFaint);
        g.draw(new Rectangle2D.Double(i, i, MOCK_W - 2 * i, MOCK_H - 2 * i));

        double[][] corners = { { o, o }, { MOCK_W - o, o }, { o, MOCK_H - o }, { MOCK_W - o, MOCK_H - o } };
        for (double[] c : corners) {
            g.setColor(INK);
            g.fill(diamond(c[0], c[1], 16));
            g.setColor(line);
            g.draw(diamond(c[0], c[1], 16));
            g.fill(diamond(c[0], c[1], 6));
        }
    }

    /** Bara kecil yang naik pelan. Sedikit dan redup supaya tidak ramai. */
    private static void embers(Graphics2D m) {
        double t = System.nanoTime() / 1e9;
        Random rng = new Random(11);
        Graphics2D e = (Graphics2D) m.create();
        for (int k = 0; k < 26; k++) {
            double x = 90 + rng.nextDouble() * (MOCK_W - 180);
            double speed = 18 + rng.nextDouble() * 26;
            double phase = rng.nextDouble() * MOCK_H;
            double size = 2.5 + rng.nextDouble() * 3.5;
            double sway = 10 + rng.nextDouble() * 18;
            double travel = (t * speed + phase) % (MOCK_H * 0.75);
            double y = MOCK_H - 60 - travel;
            double life = travel / (MOCK_H * 0.75);
            float alpha = (float) (0.55 * Math.sin(Math.PI * life));
            if (alpha <= 0.02f) {
                continue;
            }
            double sx = x + Math.sin(t * 0.8 + k) * sway;
            e.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            e.setColor(k % 3 == 0 ? new Color(214, 96, 44) : new Color(178, 52, 30));
            e.fill(new Rectangle2D.Double(sx, y, size, size));
        }
        e.dispose();
    }

    // ------------------------------------------------------------------ huruf

    /** Huruf judul (pahatan Romawi). */
    static Font display(float size) {
        return DISPLAY.deriveFont(size);
    }

    /** Huruf judul paling tebal, untuk judul besar. */
    static Font displayHeavy(float size) {
        return DISPLAY_HEAVY.deriveFont(size);
    }

    /** Huruf isi yang mudah dibaca. */
    static Font body(float size) {
        return BODY.deriveFont(size);
    }

    static Font bodyItalic(float size) {
        return BODY_ITALIC.deriveFont(size);
    }

    /** Beri jarak antarhuruf (tracking), khas teks pahatan. */
    static Font tracked(Font f, float tracking) {
        return f.deriveFont(Map.of(TextAttribute.TRACKING, tracking));
    }

    // Nama lama, dipetakan ke huruf baru.
    static Font sans(float size) {
        return body(size);
    }

    static Font sansPlain(float size) {
        return body(size);
    }

    static Font mono(float size) {
        return display(size);
    }

    // ------------------------------------------------------------------ teks

    /**
     * Tulis teks dengan bayangan tipis. center = rata tengah di x; selain itu mulai dari x.
     * cy = tengah vertikal. Mengembalikan lebar teks.
     */
    static double plain(Graphics2D m, String text, Font font, Color color, double x, double cy, boolean center) {
        if (text.isEmpty()) {
            return 0;
        }
        TextLayout tl = new TextLayout(text, font, m.getFontRenderContext());
        double w = tl.getAdvance();
        double left = center ? x - w / 2 : x;
        float base = (float) (cy + (tl.getAscent() - tl.getDescent()) / 2);
        m.setColor(new Color(0, 0, 0, 170));
        tl.draw(m, (float) left + 2, base + 3);
        m.setColor(color);
        tl.draw(m, (float) left, base);
        return w;
    }

    /** Lebar teks tanpa menggambarnya. */
    static double width(Graphics2D m, String text, Font font) {
        return text.isEmpty() ? 0 : new TextLayout(text, font, m.getFontRenderContext()).getAdvance();
    }

    /** Judul besar: huruf pahatan putih tulang (atau merah untuk kalah), tanpa gradasi. */
    static void title(Graphics2D m, String text, double cx, double cy, float size, boolean bone) {
        Font f = tracked(displayHeavy(size), 0.08f);
        plain(m, text, f, bone ? BONE : CRIMSON_LIGHT, cx, cy, true);
    }

    /** Garis pemisah dengan belah ketupat merah di tengah. */
    static void divider(Graphics2D m, double cx, double cy, double halfWidth) {
        Color line = new Color(BRONZE.getRed(), BRONZE.getGreen(), BRONZE.getBlue(), 170);
        m.setStroke(new BasicStroke(2f));
        m.setColor(line);
        m.draw(new Line2D.Double(cx - halfWidth, cy, cx - 24, cy));
        m.draw(new Line2D.Double(cx + 24, cy, cx + halfWidth, cy));
        m.setColor(CRIMSON);
        m.fill(diamond(cx, cy, 9));
        m.setColor(line);
        m.draw(diamond(cx, cy, 16));
        m.setStroke(new BasicStroke(1f));
    }

    /**
     * Satu pilihan menu, rata tengah. Yang terpilih: putih tulang dengan penanda belah ketupat merah
     * di kiri-kanan dan garis tipis di bawah. Yang lain: abu redup. Parameter plaque tidak dipakai.
     */
    void item(Graphics2D m, String label, double cx, double cy, boolean selected, String plaque) {
        Font f = tracked(display(52f), 0.12f);
        String text = label.toUpperCase();
        double w = width(m, text, f);
        plain(m, text, f, selected ? BONE : FAINT, cx, cy, true);
        if (selected) {
            double gap = 44;
            m.setColor(CRIMSON);
            m.fill(diamond(cx - w / 2 - gap, cy, 10));
            m.fill(diamond(cx + w / 2 + gap, cy, 10));
            m.setColor(new Color(CRIMSON.getRed(), CRIMSON.getGreen(), CRIMSON.getBlue(), 200));
            m.setStroke(new BasicStroke(2.5f));
            m.draw(new Line2D.Double(cx - w / 2, cy + 38, cx + w / 2, cy + 38));
            m.setStroke(new BasicStroke(1f));
        }
    }

    /** Tombol keyboard datar: batu gelap, tepi perunggu. Mengembalikan lebarnya. */
    static double keycap(Graphics2D m, String label, double x, double cy) {
        Font f = display(26f);
        double h = 46;
        double w = keycapWidth(m, label);
        Rectangle2D r = new Rectangle2D.Double(x, cy - h / 2, w, h);
        m.setColor(new Color(30, 26, 23));
        m.fill(r);
        m.setColor(new Color(BRONZE.getRed(), BRONZE.getGreen(), BRONZE.getBlue(), 200));
        m.setStroke(new BasicStroke(2f));
        m.draw(r);
        m.setStroke(new BasicStroke(1f));
        plain(m, label, f, BONE, x + w / 2, cy, true);
        return w;
    }

    static double keycapWidth(Graphics2D m, String label) {
        return Math.max(46, width(m, label, display(26f)) + 26);
    }

    /** Petunjuk tombol di kaki layar: pasangan [tombol] keterangan, rata tengah. */
    static void footer(Graphics2D m, double cy, String... pairs) {
        Font f = bodyItalic(34f);
        double gap = 56;
        double total = 0;
        for (int i = 0; i < pairs.length; i += 2) {
            total += keycapWidth(m, pairs[i]) + 14 + width(m, pairs[i + 1], f);
            if (i + 2 < pairs.length) {
                total += gap;
            }
        }
        double x = MOCK_W / 2 - total / 2;
        for (int i = 0; i < pairs.length; i += 2) {
            x += keycap(m, pairs[i], x, cy) + 14;
            x += plain(m, pairs[i + 1], f, MUTED, x, cy, false) + gap;
        }
    }

    /** Panel batu gelap bertepi perunggu. */
    static void panel(Graphics2D m, double x, double y, double w, double h) {
        Rectangle2D r = new Rectangle2D.Double(x, y, w, h);
        m.setColor(PANEL);
        m.fill(r);
        m.setStroke(new BasicStroke(2f));
        m.setColor(new Color(BRONZE.getRed(), BRONZE.getGreen(), BRONZE.getBlue(), 160));
        m.draw(r);
        m.setColor(new Color(BRONZE.getRed(), BRONZE.getGreen(), BRONZE.getBlue(), 60));
        m.draw(new Rectangle2D.Double(x + 10, y + 10, w - 20, h - 20));
        m.setStroke(new BasicStroke(1f));
    }

    static Path2D diamond(double cx, double cy, double r) {
        Path2D p = new Path2D.Double();
        p.moveTo(cx, cy - r);
        p.lineTo(cx + r, cy);
        p.lineTo(cx, cy + r);
        p.lineTo(cx - r, cy);
        p.closePath();
        return p;
    }

    // ------------------------------------------------------------------ util

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    /** Muat font dari assets/fonts; kalau gagal, pakai font logis bawaan Java. */
    private static Font load(String file, String fallback, int style) {
        Path p = Path.of("assets", "fonts", file);
        if (Files.exists(p)) {
            try {
                Font f = Font.createFont(Font.TRUETYPE_FONT, p.toFile());
                GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(f);
                return f.deriveFont(12f);
            } catch (FontFormatException | IOException e) {
                System.err.println("Gagal memuat font " + p + ", pakai font bawaan");
            }
        }
        return new Font(fallback, style, 12);
    }
}
