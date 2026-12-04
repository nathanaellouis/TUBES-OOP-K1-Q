package view;

import core.GameEngine;
import core.GameWorld;
import java.awt.AlphaComposite;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import model.bomb.Explosion;
import model.common.Direction;
import model.common.Entity;
import model.common.Position;
import model.enemy.Enemy;
import model.enemy.BossAttack;
import model.enemy.BossEncounter;
import model.enemy.BossEnemy;
import model.map.GameMap;
import model.player.Player;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;

public class GamePanel extends JPanel {
    public static final int TILE_SIZE = 48;
    public static final int COLS = 14;
    public static final int ROWS = 10;

    private static final double DEFAULT_GLIDE = 8.0;

    private final GameEngine engine;
    private final SpriteManager sprites;
    private final Map<Entity, double[]> shown = new WeakHashMap<>();
    private long lastFrameNanos = System.nanoTime();
    private double frameDt;
    private final BossAttackFx attackFx;
    private final Map<Entity, Direction> facing = new WeakHashMap<>();
    private static final int[] WALK_CYCLE = { 1, 0, 2, 0 };
    private final BufferedImage fxLayer = new BufferedImage(COLS * 16, ROWS * 16, BufferedImage.TYPE_INT_ARGB);
    private final Map<String, BufferedImage> glowCache = new HashMap<>();
    private static final Color GLOW_OUTER = new Color(255, 214, 92);
    private static final Color GLOW_INNER = new Color(255, 236, 150, 40);

    public GamePanel(GameEngine engine, SpriteManager sprites) {
        this.engine = engine;
        this.sprites = sprites;
        this.attackFx = new BossAttackFx(sprites);
        setPreferredSize(new Dimension(COLS * TILE_SIZE, ROWS * TILE_SIZE));
        setBackground(GameWindow.BG);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0;
        GameWindow.smooth(g);
        long now = System.nanoTime();
        frameDt = Math.min(0.1, (now - lastFrameNanos) / 1e9);
        lastFrameNanos = now;

        GameWorld w = engine.getWorld();
        BossEncounter encounter = w.getBossEncounter();
        BossEnemy boss = encounter == null ? null : encounter.getCurrent();
        BossAttack attack = boss == null ? null : boss.getCurrentAttack();
        attackFx.update(attack, frameDt, now / 1e9);
        int shake = attackFx.shake(attack);
        int sx = (int) Math.round((Math.random() * 2 - 1) * shake) * BossAttackFx.P;
        int sy = (int) Math.round((Math.random() * 2 - 1) * shake) * BossAttackFx.P;
        g.translate(sx, sy);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        drawMap(g);
        if (attack != null) {
            Graphics2D fx = beginFx();
            attackFx.drawGround(fx, attack, boss);
            endFx(g, fx);
            attackFx.drawGroundSprites(g, attack, boss);
        }
        drawEntities(g);
        if (attack != null) {
            double[] at = shown.getOrDefault(boss, new double[] { boss.getPosition().x(), boss.getPosition().y() });
            Graphics2D fx = beginFx();
            attackFx.drawAir(fx, attack, boss, px(at[0]), px(at[1]));
            endFx(g, fx);
            attackFx.drawAirSprites(g, attack, boss, px(at[0]), px(at[1]));
        }
        if (boss != null) {
            drawBossStatus(g, boss);
        }
        drawExitGuide(g);
        g.translate(-sx, -sy);
    }

    private void drawMap(Graphics2D g) {
        GameMap map = engine.getWorld().getCurrentMap();
        if (map == null) {
            return;
        }
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                Position p = new Position(x, y);
                draw(g, "tile_floor", p);
                draw(g, exitAware(map.getTile(p).getSpriteKey()), p);
            }
        }
    }

    private void drawEntities(Graphics2D g) {
        GameWorld w = engine.getWorld();
        double t = System.nanoTime() / 1e9;
        w.getPowerUps().getActive().forEach(e -> draw(g, e.getSpriteKey(), e.getPosition()));
        for (var b : w.getBombs().getActive()) {
            double[] at = glide(b, DEFAULT_GLIDE);
            int hop = (t * 4) % 1 < 0.5 ? 0 : -BossAttackFx.P;
            String key = frame(b.getSpriteKey(), (int) (t * 6) % 2);
            g.drawImage(sprites.get(key), px(at[0]), px(at[1]) + hop, TILE_SIZE, TILE_SIZE, null);
        }
        for (Explosion e : w.getExplosions().getActive()) {
            String key = frame(e.getSpriteKey(), (int) (t * 12) % 2);
            for (Position p : List.copyOf(e.getAffectedTiles())) {
                draw(g, key, p);
            }
        }
        for (Enemy e : w.getEnemies().getActive()) {
            drawWalker(g, e, e.getSpeed(), t);
        }
        for (Player p : w.getAlivePlayers()) {
            if (!p.isInvulnerable() || (System.currentTimeMillis() / 150) % 2 == 0) {
                drawWalker(g, p, p.getSpeed(), t);
            }
        }
    }

    private void drawWalker(Graphics2D g, Entity e, double tilesPerSecond, double t) {
        double[] at = glide(e, tilesPerSecond);
        Position target = e.getPosition();
        boolean moving = at[0] != target.x() || at[1] != target.y();
        Direction dir;
        if (e instanceof Player p) {
            dir = p.getDirection();
        } else {
            if (moving) {
                double dx = target.x() - at[0];
                double dy = target.y() - at[1];
                facing.put(e, Math.abs(dx) > Math.abs(dy) ? (dx > 0 ? Direction.RIGHT : Direction.LEFT)
                        : (dy > 0 ? Direction.DOWN : Direction.UP));
            }
            dir = facing.getOrDefault(e, Direction.DOWN);
        }
        int step = moving ? WALK_CYCLE[(int) (t * 8) % WALK_CYCLE.length] : 0;
        String base = e instanceof Player pl ? engine.getCharacter(pl.getPlayerId()).getSpriteKey() : e.getSpriteKey();
        String walkKey = base + "_" + dir.name().toLowerCase() + "_" + step;
        String key = sprites.has(walkKey) ? walkKey : frame(e.getSpriteKey(), (int) (t * 3) % 2);
        int x = px(at[0]);
        int y = px(at[1]);
        boolean glow = e instanceof BossEnemy b && b.isVulnerable() && (System.nanoTime() / 150_000_000L) % 2 == 0;
        int p = BossAttackFx.P;
        if (glow) {
            BufferedImage halo = silhouette(key, GLOW_OUTER);
            for (int[] d : new int[][] { { -p, 0 }, { p, 0 }, { 0, -p }, { 0, p } }) {
                g.drawImage(halo, x + d[0], y + d[1], TILE_SIZE, TILE_SIZE, null);
            }
        }
        g.drawImage(sprites.get(key), x, y, TILE_SIZE, TILE_SIZE, null);
        if (glow) {
            g.drawImage(silhouette(key, GLOW_INNER), x, y, TILE_SIZE, TILE_SIZE, null);
        }
    }

    private BufferedImage silhouette(String key, Color c) {
        return glowCache.computeIfAbsent(key + "#" + c.getRGB() + "#" + c.getAlpha(), k -> {
            BufferedImage out = new BufferedImage(TILE_SIZE, TILE_SIZE, BufferedImage.TYPE_INT_ARGB);
            Graphics2D sg = out.createGraphics();
            sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            sg.drawImage(sprites.get(key), 0, 0, TILE_SIZE, TILE_SIZE, null);
            sg.dispose();
            int argb = c.getRGB();
            for (int yy = 0; yy < TILE_SIZE; yy++) {
                for (int xx = 0; xx < TILE_SIZE; xx++) {
                    if ((out.getRGB(xx, yy) >>> 24) > 40) {
                        out.setRGB(xx, yy, argb);
                    } else {
                        out.setRGB(xx, yy, 0);
                    }
                }
            }
            return out;
        });
    }

    private String frame(String key, int n) {
        String candidate = key + "_" + n;
        return n == 0 || !sprites.has(candidate) ? key : candidate;
    }

    private double[] glide(Entity e, double tilesPerSecond) {
        Position p = e.getPosition();
        double[] at = shown.get(e);
        if (at == null || Math.abs(at[0] - p.x()) + Math.abs(at[1] - p.y()) > 1.5) {
            at = new double[] { p.x(), p.y() };
            shown.put(e, at);
            return at;
        }
        double step = tilesPerSecond * frameDt;
        at[0] = approach(at[0], p.x(), step);
        at[1] = approach(at[1], p.y(), step);
        return at;
    }

    private static double approach(double from, double to, double step) {
        return from < to ? Math.min(to, from + step) : Math.max(to, from - step);
    }

    private static int px(double tiles) {
        return (int) Math.round(tiles * TILE_SIZE / BossAttackFx.P) * BossAttackFx.P;
    }

    private Graphics2D beginFx() {
        Graphics2D fx = fxLayer.createGraphics();
        fx.setComposite(AlphaComposite.Clear);
        fx.fillRect(0, 0, fxLayer.getWidth(), fxLayer.getHeight());
        fx.setComposite(AlphaComposite.SrcOver);
        fx.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        fx.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        fx.scale(1.0 / BossAttackFx.P, 1.0 / BossAttackFx.P);
        return fx;
    }

    private void endFx(Graphics2D g, Graphics2D fx) {
        fx.dispose();
        g.drawImage(fxLayer, 0, 0, COLS * TILE_SIZE, ROWS * TILE_SIZE, null);
    }

    private void drawBossStatus(Graphics2D g, BossEnemy boss) {
        double[] at = shown.getOrDefault(boss, new double[] { boss.getPosition().x(), boss.getPosition().y() });
        int bx = px(at[0]);
        int by = px(at[1]);
        int p = BossAttackFx.P;
        int pip = TILE_SIZE / boss.getMaxHealth();
        for (int i = 0; i < boss.getMaxHealth(); i++) {
            g.setColor(new Color(20, 20, 28));
            g.fillRect(bx + i * pip, by - 3 * p, pip, 3 * p);
            g.setColor(i < boss.getHealth() ? new Color(225, 52, 52) : new Color(78, 82, 98));
            g.fillRect(bx + i * pip + p, by - 2 * p, pip - 2 * p, p);
        }
        if (boss.isVulnerable()) {
            drawDizzy(g, bx, by);
        }
    }

    private static void drawDizzy(Graphics2D g, int bx, int by) {
        int p = BossAttackFx.P;
        double t = System.nanoTime() / 1e9;
        int cx = bx + TILE_SIZE / 2;
        int cy = by + 3 * p;
        double rx = TILE_SIZE * 0.32;
        double ry = 1.5 * p;
        Color dark = new Color(40, 30, 16);
        for (int i = 0; i < 3; i++) {
            double a = t * 2 * Math.PI / 1.1 + i * 2 * Math.PI / 3;
            int sx = (int) Math.round((cx + Math.cos(a) * rx) / p) * p;
            int sy = (int) Math.round((cy + Math.sin(a) * ry) / p) * p;
            if (Math.sin(a) > 0) {
                g.setColor(dark);
                g.fillRect(sx - 2 * p, sy - p, 5 * p, 3 * p);
                g.fillRect(sx - p, sy - 2 * p, 3 * p, 5 * p);
                g.setColor(new Color(255, 224, 84));
                g.fillRect(sx - p, sy, 3 * p, p);
                g.fillRect(sx, sy - p, p, 3 * p);
                g.setColor(new Color(255, 252, 228));
                g.fillRect(sx, sy, p, p);
            } else {
                g.setColor(new Color(176, 140, 52));
                g.fillRect(sx - p, sy, 3 * p, p);
                g.fillRect(sx, sy - p, p, 3 * p);
            }
        }
    }

    private String exitAware(String spriteKey) {
        if (!spriteKey.equals("tile_exit")) {
            return spriteKey;
        }
        return engine.getWorld().allEnemiesDefeated() ? "exit_open" : "exit_locked";
    }

    private void drawExitGuide(Graphics2D g) {
        GameWorld w = engine.getWorld();
        GameMap map = w.getCurrentMap();
        if (map == null || !w.allEnemiesDefeated()) {
            return;
        }
        double t = System.nanoTime() / 1e9;
        Position exit = map.getExitPosition();
        int x = exit.x() * TILE_SIZE;
        int y = exit.y() * TILE_SIZE;
        if ((t * 3) % 1 < 0.5) {
            BossAttackFx.outline(g, x, y, new Color(80, 210, 100));
        }
        int bounce = (int) (Math.abs(Math.sin(t * 4)) * 3) * BossAttackFx.P;
        g.drawImage(sprites.get("fx_arrow"), x, y - TILE_SIZE * 3 / 4 - bounce, TILE_SIZE, TILE_SIZE, null);
    }

    private void draw(Graphics2D g, String spriteKey, Position p) {
        g.drawImage(sprites.get(spriteKey), p.x() * TILE_SIZE, p.y() * TILE_SIZE, TILE_SIZE, TILE_SIZE, null);
    }
}
