package view;

import model.common.Position;
import model.enemy.AttackPattern;
import model.enemy.BossAttack;
import model.enemy.BossEnemy;
import model.enemy.LaserSweep;
import model.enemy.MissileBarrage;
import model.enemy.VegaBeam;
import model.enemy.XBeam;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;

/**
 * Efek visual serangan boss untuk tampilan 2D, bergaya pixel art (pengganti tanda '!').
 *
 * GamePanel memberi Graphics2D milik kanvas beresolusi rendah (1 piksel seni = P piksel layar,
 * tanpa anti-aliasing), jadi semua bentuk di sini otomatis jadi kotak-kotak seperti sprite.
 * Tidak ada gradasi: cahaya = cincin warna padat, transparan = pola dither.
 *
 * Peringatan (1 detik): petak bahaya berkedip makin cepat, bidikan menyempit dan misil jatuh
 * (Missile Barrage) atau garis bidik dan boss mengisi daya (serangan sinar).
 * Aktif: ledakan misil atau sinar energi. Bentuk, target, dan waktu tetap dari model (BossAttack).
 *
 * Sprite gambar (fx_missile dan petir Altair fx_zeus_*) digambar langsung di layar lewat
 * drawGroundSprites/drawAirSprites, bukan di kanvas resolusi rendah, supaya detailnya tidak hilang.
 * Kalau sprite petir tidak ada di assets/, serangan Altair kembali memakai efek pixel.
 */
final class BossAttackFx {

    private static final int T = GamePanel.TILE_SIZE;
    static final int P = T / 16; // satu piksel seni

    // Warna dari palet sprite (PixelSprites).
    private static final Color WHITE = new Color(245, 245, 245);
    private static final Color YELLOW = new Color(255, 222, 60);
    private static final Color ORANGE = new Color(255, 150, 40);
    private static final Color RED = new Color(225, 52, 52);
    private static final Color DARK_RED = new Color(140, 28, 38);
    private static final Color PINK = new Color(255, 150, 190);
    private static final Color CYAN = new Color(80, 215, 235);
    private static final Color DARK_CYAN = new Color(20, 120, 145);
    private static final Color PURPLE = new Color(155, 75, 210);
    private static final Color DARK_PURPLE = new Color(85, 40, 125);
    private static final Color SMOKE = new Color(125, 130, 146);
    private static final Color DARK_SMOKE = new Color(78, 82, 98);
    private static final Color SHADOW = new Color(20, 20, 28);
    private static final Color SCORCH = new Color(40, 30, 26);

    /** Tiga warna per serangan: gelap, utama, terang. */
    private record Palette(Color dark, Color mid, Color light) { }

    private final SpriteManager sprites;
    private BossAttack tracked;
    private double warnTime;
    private double activeTime;
    private double time;

    BossAttackFx(SpriteManager sprites) {
        this.sprites = sprites;
    }

    /** Majukan jam animasi; dihitung dari frame yang tampil, jadi ikut berhenti saat pause. */
    void update(BossAttack a, double dt, double now) {
        time = now;
        if (a != tracked) {
            tracked = a;
            warnTime = 0;
            activeTime = 0;
        }
        if (a == null) {
            return;
        }
        if (a.isWarning()) {
            warnTime += dt;
        } else if (a.isActive()) {
            activeTime += dt;
        }
    }

    /** Besar getaran layar dalam piksel seni. */
    int shake(BossAttack a) {
        if (a == null || !a.isActive()) {
            return 0;
        }
        if (isMissile(a)) {
            return activeTime < 0.3 ? 2 : 0;
        }
        return a.getPattern() instanceof XBeam && activeTime < 0.25 ? 1 : 0;
    }

    // ------------------------------------------------------------------ lapisan bawah (di bawah entity)

    void drawGround(Graphics2D g, BossAttack a, BossEnemy boss) {
        if (usesZeusSprites(a)) {
            return;
        }
        Palette pal = palette(a);
        double p = warnProgress();
        boolean warn = a.isWarning();
        boolean blinkOn = (time * (3 + 9 * p)) % 1 < 0.6; // kedip makin cepat menjelang tembakan
        for (Position t : a.getTargets()) {
            int x = t.x() * T;
            int y = t.y() * T;
            if (warn) {
                dither(g, x, y, pal.mid(), blinkOn ? 2 : 4);
                if (blinkOn) {
                    outline(g, x, y, pal.light());
                }
            } else if (isMissile(a)) {
                dither(g, x, y, SCORCH, activeTime < 0.6 ? 2 : 4); // bekas hangus
            } else {
                dither(g, x, y, pal.mid(), 2);
            }
        }
        if (isMissile(a)) {
            for (Position t : a.getTargets()) {
                int cx = t.x() * T + T / 2;
                int cy = t.y() * T + T / 2;
                if (warn) {
                    drawBrackets(g, t.x() * T, t.y() * T, p, pal);
                } else if (activeTime < 0.45) {
                    double k = activeTime / 0.45;
                    double r = (0.3 + 1.1 * k) * T;
                    g.setColor(k < 0.5 ? WHITE : YELLOW);
                    g.setStroke(new BasicStroke(P * (k < 0.5 ? 2 : 1)));
                    g.draw(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
                }
            }
        } else if (warn) {
            for (int[] run : beamRuns(a, boss)) {
                marchingDashes(g, run, runHorizontal(a, boss, run), blinkOn ? pal.light() : pal.mid());
            }
        }
    }

    /** Bidikan misil: empat siku di sudut petak yang menyempit ke tengah, plus titik tengah berkedip. */
    private void drawBrackets(Graphics2D g, int x, int y, double p, Palette pal) {
        int inset = snap((0.02 + 0.22 * p) * T);
        int len = 4 * P;
        g.setColor(pal.light());
        int l = x + inset;
        int r = x + T - inset - P;
        int top = y + inset;
        int bottom = y + T - inset - P;
        for (int[] c : new int[][] { { l, top, 1, 1 }, { r, top, -1, 1 }, { l, bottom, 1, -1 }, { r, bottom, -1, -1 } }) {
            for (int i = 0; i < len; i += P) {
                g.fillRect(c[0] + c[2] * i, c[1], P, P);
                g.fillRect(c[0], c[1] + c[3] * i, P, P);
            }
        }
        if ((time * 8) % 1 < 0.5) {
            g.setColor(WHITE);
            g.fillRect(x + T / 2 - P, y + T / 2 - P, 2 * P, 2 * P);
        }
    }

    /** Garis bidik putus-putus yang berjalan sepanjang jalur sinar (3 piksel nyala, 2 mati). */
    private void marchingDashes(Graphics2D g, int[] run, boolean horizontal, Color c) {
        g.setColor(c);
        int offset = (int) (time * 20) % 5;
        int[] e = runEnds(run, horizontal);
        int length = horizontal ? e[2] - e[0] : e[3] - e[1];
        for (int i = 0; i < length; i += P) {
            if (((i / P) + offset) % 5 < 3) {
                if (horizontal) {
                    g.fillRect(e[0] + i, e[1] - P / 2, P, P);
                } else {
                    g.fillRect(e[0] - P / 2, e[1] + i, P, P);
                }
            }
        }
    }

    // ------------------------------------------------------------------ lapisan atas (di atas entity)

    /** bossX/bossY = posisi gambar boss dalam piksel layar (pojok kiri atas petaknya). */
    void drawAir(Graphics2D g, BossAttack a, BossEnemy boss, int bossX, int bossY) {
        if (usesZeusSprites(a)) {
            return;
        }
        Palette pal = palette(a);
        if (isMissile(a)) {
            for (Position t : a.getTargets()) {
                int cx = t.x() * T + T / 2;
                int cy = t.y() * T + T / 2;
                if (a.isWarning()) {
                    drawMissile(g, cx, cy, warnProgress());
                } else if (activeTime < 0.8) {
                    drawImpact(g, cx, cy, t.x() + t.y());
                }
            }
            if (a.isWarning() && warnTime < 0.25) {
                bands(g, bossX + T / 2, bossY + P * 3, T * 0.45 * (1 - warnTime / 0.25), YELLOW, WHITE);
            }
            return;
        }
        List<int[]> runs = beamRuns(a, boss);
        double width = a.isWarning() ? 0 : beamWidth(a, boss);
        for (int i = 0; i < runs.size(); i++) {
            int[] run = runs.get(i);
            boolean horizontal = runHorizontal(a, boss, run);
            if (a.isWarning()) {
                drawAimLine(g, run, horizontal, pal);
            } else {
                drawBeam(g, run, horizontal, pal, width, i);
            }
        }
        if (!a.isWarning() && width > 0) {
            if (a.getPattern() instanceof XBeam) {
                crossing(runs).ifPresent(t -> star(g, t.x() * T + T / 2, t.y() * T + T / 2,
                        (int) Math.round(5 + 3 * width), pal));
            }
        }
        drawCharge(g, a, pal, bossX + T / 2, bossY + T / 2);
    }

    /** Asap dan bayangan misil yang jatuh; sprite misilnya sendiri digambar di drawAirSprites. */
    private void drawMissile(Graphics2D g, int cx, int cy, double progress) {
        // Bayangan di target: membesar saat misil mendekat.
        int sw = snap((0.25 + 0.45 * progress) * T);
        g.setColor(SHADOW);
        g.fill(new Ellipse2D.Double(cx - sw / 2.0, cy - P, sw, 2 * P + snap(progress * 2 * P)));
        // Jejak asap: kotak yang mengecil makin ke atas.
        int spriteTop = missileTop(cy, progress);
        for (int i = 0; i < 6; i++) {
            int size = Math.max(P, (4 - i * 2 / 3) * P);
            int y = spriteTop - i * 4 * P;
            int wobble = ((int) (time * 10) + i) % 2 == 0 ? 0 : P;
            g.setColor(i < 2 ? SMOKE : DARK_SMOKE);
            g.fillRect(cx - size / 2 + wobble, y, size, size);
        }
        if ((time * 16) % 1 < 0.5) { // api pendorong berkedip
            g.setColor(YELLOW);
            g.fillRect(cx - P, spriteTop - P, 2 * P, P);
        }
    }

    /** Sisi atas sprite misil: jatuh dari 7 petak di atas target, makin cepat menjelang tembakan. */
    private static int missileTop(int cy, double progress) {
        double fall = 1 - progress;
        return snap(cy - fall * fall * 7 * T) - 14 * P;
    }

    // ------------------------------------------------------------------ sprite di layar penuh

    /** Petak bahaya serangan petir Altair: sprite fx_zeus_warning yang berkedip makin cepat. */
    void drawGroundSprites(Graphics2D g, BossAttack a, BossEnemy boss) {
        if (!usesZeusSprites(a) || !a.isWarning()) {
            return;
        }
        double p = warnProgress();
        boolean blinkOn = (time * (3 + 9 * p)) % 1 < 0.6;
        for (Position t : a.getTargets()) {
            sprite(g, "fx_zeus_warning", t.x() * T + T / 2, t.y() * T + T / 2, T, blinkOn ? 1f : 0.45f);
        }
    }

    /** Sprite di atas entity: misil Cerberus yang jatuh, dan petir Altair (peringatan lalu sinar aktif). */
    void drawAirSprites(Graphics2D g, BossAttack a, BossEnemy boss, int bossX, int bossY) {
        if (isMissile(a)) {
            if (a.isWarning()) {
                for (Position t : a.getTargets()) {
                    int cx = t.x() * T + T / 2;
                    g.drawImage(sprites.get("fx_missile"), cx - T / 2, missileTop(t.y() * T + T / 2, warnProgress()), T, T, null);
                }
            }
            return;
        }
        if (!usesZeusSprites(a)) {
            return;
        }
        List<int[]> runs = beamRuns(a, boss);
        Optional<Position> cross = a.getPattern() instanceof XBeam ? crossing(runs) : Optional.empty();
        int bx = bossX + T / 2;
        int by = bossY + T / 2;
        if (a.isWarning()) {
            double p = warnProgress();
            // Boss mengumpulkan petir: bola cahaya membesar, ikon petir melayang di atas kepala.
            sprite(g, "fx_zeus_orb", bx, by, (int) ((0.5 + 0.6 * p) * T), (float) (0.5 + 0.5 * p));
            int bob = (int) (Math.sin(time * 6) * P);
            if ((time * (4 + 10 * p)) % 1 < 0.7) {
                sprite(g, "fx_zeus_bolt", bx, bossY - T / 2 + bob, T * 3 / 4, 1f);
            }
            cross.ifPresent(c -> sprite(g, "fx_zeus_xbeam", c.x() * T + T / 2, c.y() * T + T / 2, T,
                    (float) (0.35 + 0.5 * p)));
            return;
        }
        if (!a.isActive()) {
            return;
        }
        float alpha = (float) beamWidth(a, boss);
        if (alpha <= 0) {
            return;
        }
        int frame = (int) (time * 12) % 2;
        for (int[] run : runs) {
            boolean horizontal = runHorizontal(a, boss, run);
            String key = (horizontal ? "fx_zeus_bolt_h" : "fx_zeus_bolt_v") + (frame == 1 ? "_1" : "");
            for (int x = run[0]; x <= run[2]; x++) {
                for (int y = run[1]; y <= run[3]; y++) {
                    if (cross.isPresent() && cross.get().x() == x && cross.get().y() == y) {
                        continue;
                    }
                    sprite(g, key, x * T + T / 2, y * T + T / 2, T, alpha);
                }
            }
            // Percikan di ujung sinar yang jauh dari boss.
            for (int[] end : new int[][] { { run[0], run[1] }, { run[2], run[3] } }) {
                Position bp = boss.getPosition();
                if (Math.abs(end[0] - bp.x()) + Math.abs(end[1] - bp.y()) > 1) {
                    sprite(g, "fx_zeus_orb", end[0] * T + T / 2, end[1] * T + T / 2, T * 4 / 5, alpha);
                }
            }
        }
        cross.ifPresent(c -> sprite(g, frame == 0 ? "fx_zeus_cross" : "fx_zeus_cross_1",
                c.x() * T + T / 2, c.y() * T + T / 2, T * 5 / 4, alpha));
        sprite(g, "fx_zeus_orb", bx, by, (int) (T * ((time * 20) % 1 < 0.5 ? 0.8 : 0.7)), alpha);
    }

    /** Gambar sprite berpusat di (cx, cy) dengan sisi size piksel dan transparansi alpha. */
    private void sprite(Graphics2D g, String key, int cx, int cy, int size, float alpha) {
        Composite oldComposite = g.getComposite();
        Object oldInterp = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, alpha))));
        if (size != T) {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        }
        g.drawImage(sprites.get(key), cx - size / 2, cy - size / 2, size, size, null);
        g.setComposite(oldComposite);
        if (oldInterp != null) {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldInterp);
        }
    }

    /** Serangan Altair memakai sprite petir dari assets/ kalau tersedia. */
    private boolean usesZeusSprites(BossAttack a) {
        AttackPattern p = a.getPattern();
        return (p instanceof VegaBeam || p instanceof XBeam) && sprites.has("fx_zeus_bolt_h");
    }

    /** Ledakan misil: cincin api padat yang mengembang lalu mengecil, ditambah kepulan asap. */
    private void drawImpact(Graphics2D g, int cx, int cy, int seed) {
        double k = activeTime / 0.8;
        double grow = activeTime < 0.15 ? activeTime / 0.15 : 1 - (activeTime - 0.15) / 0.65;
        for (int i = 0; i < 3; i++) {
            double ang = i * 2.1 + seed;
            int px = cx + (int) (0.35 * T * Math.cos(ang) * Math.min(1, k * 3));
            int py = cy + (int) (0.35 * T * Math.sin(ang) * Math.min(1, k * 3)) - (int) (0.7 * T * k);
            bands(g, px, py, (0.28 - 0.18 * k) * T, DARK_SMOKE, SMOKE);
        }
        bands(g, cx, cy, Math.max(0, grow) * 0.62 * T, DARK_RED, RED, ORANGE, YELLOW, WHITE);
    }

    /** Sinar bidik setebal satu piksel seni yang berkedip makin cepat. */
    private void drawAimLine(Graphics2D g, int[] run, boolean horizontal, Palette pal) {
        double p = warnProgress();
        if ((time * (6 + 14 * p)) % 1 < 0.4) {
            return;
        }
        int[] e = runEnds(run, horizontal);
        g.setColor(p > 0.6 ? pal.light() : pal.mid());
        if (horizontal) {
            g.fillRect(e[0], e[1] - P / 2, e[2] - e[0], P);
        } else {
            g.fillRect(e[0] - P / 2, e[1], P, e[3] - e[1]);
        }
    }

    /** Sinar aktif: tiga pita warna padat (gelap, utama, inti putih), ujung menyala, dan percikan. */
    private void drawBeam(Graphics2D g, int[] run, boolean horizontal, Palette pal, double width, int seed) {
        int outer = (int) Math.round(10 * width);
        if (outer < 1) {
            return;
        }
        int mid = Math.max(1, (int) Math.round(6 * width));
        int core = Math.max(1, (int) Math.round(2 * width));
        int[] e = runEnds(run, horizontal);
        int[][] layers = { { outer, 0 }, { mid, 1 }, { core, 2 } };
        Color[] colors = { pal.dark(), pal.mid(), WHITE };
        for (int[] layer : layers) {
            int thick = layer[0] * P;
            g.setColor(colors[layer[1]]);
            if (horizontal) {
                g.fillRect(e[0], snap(e[1] - thick / 2.0), e[2] - e[0], thick);
            } else {
                g.fillRect(snap(e[0] - thick / 2.0), e[1], thick, e[3] - e[1]);
            }
        }
        bands(g, e[0], e[1], outer * P * 0.7, pal.mid(), pal.light(), WHITE);
        bands(g, e[2], e[3], outer * P * 0.7, pal.mid(), pal.light(), WHITE);
        Random rnd = new Random((long) (time * 20) * 31 + seed);
        int length = horizontal ? e[2] - e[0] : e[3] - e[1];
        for (int i = 0; i < 2 + length / T * 2; i++) {
            int along = snap(rnd.nextDouble() * length);
            int across = snap((rnd.nextDouble() - 0.5) * (outer + 4) * P);
            g.setColor(rnd.nextBoolean() ? WHITE : pal.light());
            if (horizontal) {
                g.fillRect(e[0] + along, e[1] + across, P, P);
            } else {
                g.fillRect(e[0] + across, e[1] + along, P, P);
            }
        }
    }

    /** Kilatan bintang plus di titik silang X-Beam. */
    private void star(Graphics2D g, int cx, int cy, int arm, Palette pal) {
        cx = snap(cx);
        cy = snap(cy);
        g.setColor(pal.light());
        g.fillRect(cx - arm * P, cy - P, 2 * arm * P, 2 * P);
        g.fillRect(cx - P, cy - arm * P, 2 * P, 2 * arm * P);
        bands(g, cx, cy, arm * P * 0.6, pal.light(), WHITE);
    }

    /** Boss mengisi daya: bola cahaya membesar dan kotak energi berputar menuju tubuhnya. */
    private void drawCharge(Graphics2D g, BossAttack a, Palette pal, int bx, int by) {
        if (a.isWarning()) {
            double p = warnProgress();
            bands(g, bx, by, (0.12 + 0.28 * p) * T, pal.mid(), pal.light(), WHITE);
            for (int i = 0; i < 8; i++) {
                double phase = (time * 1.8 + i / 8.0) % 1;
                double dist = 0.9 * T * (1 - phase);
                double ang = i * Math.PI / 4 + time;
                g.setColor(phase > 0.5 ? pal.light() : pal.mid());
                g.fillRect(snap(bx + dist * Math.cos(ang)), snap(by + dist * Math.sin(ang)), P, P);
            }
        } else if (a.isActive()) {
            bands(g, bx, by, ((time * 20) % 1 < 0.5 ? 0.38 : 0.32) * T, pal.mid(), pal.light(), WHITE);
        }
    }

    // ------------------------------------------------------------------ bentuk serangan

    private double warnProgress() {
        return Math.min(1, warnTime / BossEnemy.WARNING_TIME);
    }

    /** Tebal sinar 0..1: membuka cepat, berdenyut, lalu menyempit menjelang selesai. */
    private double beamWidth(BossAttack a, BossEnemy boss) {
        double duration = a.getPattern().getDuration(boss.getCurrentPhase());
        double open = Math.min(1, activeTime / 0.08);
        double close = Math.max(0, Math.min(1, (duration - activeTime) / 0.15));
        return open * close * ((time * 15) % 1 < 0.5 ? 1 : 0.8);
    }

    private static boolean isMissile(BossAttack a) {
        return a.getPattern() instanceof MissileBarrage;
    }

    private static Palette palette(BossAttack a) {
        AttackPattern p = a.getPattern();
        if (p instanceof MissileBarrage) {
            return new Palette(DARK_RED, ORANGE, YELLOW);
        }
        if (p instanceof LaserSweep) {
            return new Palette(DARK_RED, RED, PINK);
        }
        if (p instanceof VegaBeam) {
            return new Palette(DARK_CYAN, CYAN, WHITE);
        }
        return new Palette(DARK_PURPLE, PURPLE, PINK); // X-Beam
    }

    /** Ruas garis lurus dari petak target serangan sinar: {x0, y0, x1, y1}, inklusif. */
    private static List<int[]> beamRuns(BossAttack a, BossEnemy boss) {
        List<int[]> result = new ArrayList<>();
        if (isMissile(a)) {
            return result;
        }
        boolean cross = a.getPattern() instanceof XBeam;
        boolean horizontal = boss.getDirection().isHorizontal();
        if (cross || horizontal) {
            result.addAll(runs(a.getTargets(), true, cross));
        }
        if (cross || !horizontal) {
            result.addAll(runs(a.getTargets(), false, cross));
        }
        return result;
    }

    private static List<int[]> runs(Set<Position> cells, boolean horizontal, boolean skipSingles) {
        Map<Integer, List<Integer>> lines = new TreeMap<>();
        for (Position p : cells) {
            lines.computeIfAbsent(horizontal ? p.y() : p.x(), k -> new ArrayList<>()).add(horizontal ? p.x() : p.y());
        }
        List<int[]> out = new ArrayList<>();
        lines.forEach((line, list) -> {
            Collections.sort(list);
            int start = list.get(0);
            int prev = start;
            for (int i = 1; i <= list.size(); i++) {
                if (i < list.size() && list.get(i) == prev + 1) {
                    prev = list.get(i);
                    continue;
                }
                if (!skipSingles || prev > start) {
                    out.add(horizontal ? new int[] { start, line, prev, line } : new int[] { line, start, line, prev });
                }
                if (i < list.size()) {
                    start = list.get(i);
                    prev = start;
                }
            }
        });
        return out;
    }

    /** Ruas mendatar? Ruas satu petak mengikuti arah hadap boss saat serangan dimulai. */
    private static boolean runHorizontal(BossAttack a, BossEnemy boss, int[] run) {
        if (run[0] != run[2] || run[1] != run[3]) {
            return run[1] == run[3];
        }
        return boss.getDirection().isHorizontal() && !(a.getPattern() instanceof XBeam);
    }

    /** Titik ujung ruas dalam piksel layar: {x0, y0, x1, y1}, dari tepi petak pertama sampai tepi petak terakhir. */
    private static int[] runEnds(int[] run, boolean horizontal) {
        if (horizontal) {
            int y = run[1] * T + T / 2;
            return new int[] { run[0] * T, y, (run[2] + 1) * T, y };
        }
        int x = run[0] * T + T / 2;
        return new int[] { x, run[1] * T, x, (run[3] + 1) * T };
    }

    /** Petak tempat dua sinar X-Beam bersilang. */
    private static Optional<Position> crossing(List<int[]> runs) {
        for (int[] h : runs) {
            for (int[] v : runs) {
                if (h[1] == h[3] && h[0] != h[2] && v[0] == v[2] && v[1] != v[3]
                        && v[0] >= h[0] && v[0] <= h[2] && h[1] >= v[1] && h[1] <= v[3]) {
                    return Optional.of(new Position(v[0], h[1]));
                }
            }
        }
        return Optional.empty();
    }

    // ------------------------------------------------------------------ primitif pixel

    static int snap(double screenPx) {
        return (int) Math.floor(screenPx / P) * P;
    }

    /** Transparansi gaya pixel art: isi petak dengan titik selang-seling (step 2 = 50%, 4 = 25%). */
    private static void dither(Graphics2D g, int x, int y, Color c, int step) {
        g.setColor(c);
        for (int j = 0; j < 16; j++) {
            for (int i = 0; i < 16; i++) {
                boolean on = step == 2 ? (i + j) % 2 == 0 : j % 2 == 0 && (i + j) % 4 == 0;
                if (on) {
                    g.fillRect(x + i * P, y + j * P, P, P);
                }
            }
        }
    }

    /** Bingkai satu piksel seni di tepi petak. */
    static void outline(Graphics2D g, int x, int y, Color c) {
        g.setColor(c);
        g.fillRect(x, y, T, P);
        g.fillRect(x, y + T - P, T, P);
        g.fillRect(x, y, P, T);
        g.fillRect(x + T - P, y, P, T);
    }

    /** Lingkaran berlapis warna padat dari luar ke dalam (pengganti cahaya bergradasi). */
    private static void bands(Graphics2D g, int cx, int cy, double r, Color... outerToInner) {
        for (int i = 0; i < outerToInner.length; i++) {
            double rr = r * (1 - i / (double) outerToInner.length);
            if (rr < P) {
                break;
            }
            g.setColor(outerToInner[i]);
            g.fill(new Ellipse2D.Double(cx - rr, cy - rr, 2 * rr, 2 * rr));
        }
    }
}
