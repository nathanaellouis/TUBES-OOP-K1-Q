package view;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Penyedia gambar untuk tiap spriteKey (dari Renderable.getSpriteKey()).
 * Kalau ada file assets/<key>.png, gambar itu dipakai (diperkecil halus ke ukuran tile kalau perlu;
 * file aslinya tidak diubah). Kalau tidak ada, dipakai pixel art bawaan dari PixelSprites.
 */
public class SpriteManager {
    public static final int SIZE = GamePanel.TILE_SIZE;

    /** Tokoh yang punya animasi berjalan 4 arah x 3 frame (key: nama_arah_frame). */
    public static final List<String> WALKERS = List.of("player_1", "player_2", "enemy_normal",
            "char_laufey", "char_odin", "char_thor", "char_tyr", "char_baldur"); // [Bonus] karakter pilihan

    /** Semua gambar yang dipakai game = daftar file assets/<key>.png yang bisa diganti aset asli. */
    public static final List<String> KNOWN_KEYS = buildKeys();

    private static List<String> buildKeys() {
        List<String> keys = new ArrayList<>();
        for (String who : WALKERS) {
            for (String dir : List.of("down", "up", "left", "right")) {
                for (int frame = 0; frame < 3; frame++) {
                    keys.add(who + "_" + dir + "_" + frame);
                }
            }
        }
        keys.addAll(List.of(
            "boss_cerberus", "boss_cerberus_1", "boss_altair", "boss_altair_1",
            "bomb_normal", "bomb_normal_1", "bomb_pumped", "bomb_pumped_1", "bomb_remote", "bomb_remote_1",
            "explosion", "explosion_1",
            "powerup_bombup", "powerup_fireup", "powerup_speedup", "powerup_remote", "powerup_heart",
            "tile_floor", "exit_locked", "exit_open", "switch_idle", "switch_pressed",
            "block_indestructible", "block_destructible",
            "gate_closed", "gate_closing", "gate_open",
            "laser_active", "laser_warning", "laser_inactive",
            "fx_missile", "fx_arrow"));
        return List.copyOf(keys);
    }

    /**
     * Sprite efek serangan Altair (petir). Hanya dari assets/, tanpa pixel art pengganti;
     * kalau filenya tidak ada, BossAttackFx memakai efek pixel bawaan.
     */
    public static final List<String> EFFECT_KEYS = List.of(
        "fx_zeus_bolt", "fx_zeus_xbeam", "fx_zeus_warning", "fx_zeus_orb",
        "fx_zeus_bolt_h", "fx_zeus_bolt_h_1", "fx_zeus_bolt_v", "fx_zeus_bolt_v_1",
        "fx_zeus_cross", "fx_zeus_cross_1");

    private final Map<String, BufferedImage> cache = new ConcurrentHashMap<>();
    private final Map<String, Boolean> available = new ConcurrentHashMap<>();
    private final Path assetDir;

    public SpriteManager() {
        this(Path.of("assets"));
    }

    public SpriteManager(Path assetDir) {
        this.assetDir = assetDir;
    }

    private final Map<String, BufferedImage> rawCache = new ConcurrentHashMap<>();

    /**
     * Gambar asli dari assets tanpa diperkecil ke ukuran tile, untuk ditampilkan besar dan tetap tajam
     * (layar pilih karakter). Kalau filenya tidak ada, dipakai versi tile.
     */
    public BufferedImage raw(String key) {
        return rawCache.computeIfAbsent(key, k -> {
            Path file = assetDir.resolve(k + ".png");
            try {
                BufferedImage img = Files.exists(file) ? ImageIO.read(file.toFile()) : null;
                return img != null ? img : get(k);
            } catch (IOException e) {
                return get(k);
            }
        });
    }

    /** Ambil gambar untuk key. Dibuat sekali, lalu disimpan di cache. */
    public BufferedImage get(String key) {
        return cache.computeIfAbsent(key, this::loadOrCreate);
    }

    /** Ada gambar untuk key ini (file aset atau pixel art bawaan)? Dipakai untuk memilih frame animasi. */
    public boolean has(String key) {
        return available.computeIfAbsent(key, k -> Files.exists(assetDir.resolve(k + ".png")) || PixelSprites.has(k));
    }

    /** Siapkan semua gambar di awal, supaya game tidak tersendat saat main. */
    public void preload() {
        for (String key : KNOWN_KEYS) {
            get(key);
        }
        for (String key : EFFECT_KEYS) {
            if (has(key)) {
                get(key);
            }
        }
    }

    private BufferedImage loadOrCreate(String key) {
        Path file = assetDir.resolve(key + ".png");
        if (Files.exists(file)) {
            try {
                BufferedImage img = ImageIO.read(file.toFile());
                if (img != null) return fitToTile(img);
            } catch (IOException e) {
                System.err.println("Gagal memuat " + file + ", pakai gambar pengganti");
            }
        }
        return createFallback(key);
    }

    /**
     * Aset bisa beresolusi lain (mis. 64 x 64) dari tile 48 px. Diperkecil sekali di sini dengan
     * penghalusan, bukan nearest neighbor yang akan membuang tiap baris/kolom ke-4.
     */
    private static BufferedImage fitToTile(BufferedImage img) {
        if (img.getWidth() == SIZE && img.getHeight() == SIZE) {
            return img;
        }
        BufferedImage out = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(img, 0, 0, SIZE, SIZE, null);
        g.dispose();
        return out;
    }

    /** Gambar pengganti: pixel art bawaan; key tak dikenal jadi kotak magenta supaya ketahuan. */
    BufferedImage createFallback(String key) {
        return PixelSprites.render(key, SIZE).orElseGet(() -> {
            BufferedImage img = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setColor(Color.MAGENTA);
            g.fillRect(0, 0, SIZE, SIZE);
            g.dispose();
            return img;
        });
    }
}
