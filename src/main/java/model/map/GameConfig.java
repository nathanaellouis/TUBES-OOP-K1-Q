package model.map;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.function.Function;
import exception.MapLoadException;

/**
 * Konfigurasi permainan yang dibaca dari config/game.properties.
 * Setiap kunci punya nilai default sesuai spesifikasi, jadi game tetap jalan
 * walau file konfigurasi tidak ada.
 *
 * Konstanta ukuran map dan durasi mekanisme dikumpulkan di sini supaya tidak
 * ada "angka ajaib" tersebar di kode modul lain.
 */
public final class GameConfig {

    public static final int MAP_WIDTH = 14;
    public static final int MAP_HEIGHT = 10;
    public static final int NORMAL_ENEMY_SPAWN_COUNT = 5;

    public static final String KEY_MAP_PATH = "map.path";
    public static final String KEY_TIMER_SECONDS = "game.timerSeconds";
    public static final String KEY_SECURITY_DISABLE_SECONDS = "security.disableSeconds";
    public static final String KEY_SECURITY_WARNING_SECONDS = "security.warningSeconds";
    public static final String KEY_TICK_MILLIS = "game.tickMillis";

    private static final Map<String, String> DEFAULTS = Map.of(
            KEY_MAP_PATH, "config/maps/black_fortress.txt",
            KEY_TIMER_SECONDS, "300",
            KEY_SECURITY_DISABLE_SECONDS, "6",
            KEY_SECURITY_WARNING_SECONDS, "1",
            KEY_TICK_MILLIS, "50"
    );

    private final Map<String, String> values;

    private GameConfig(Map<String, String> values) {
        this.values = Collections.unmodifiableMap(values);
    }

    /** Konfigurasi default tanpa membaca file. */
    public static GameConfig defaults() {
        return new GameConfig(new HashMap<>(DEFAULTS));
    }

    /**
     * Baca file properties. Kunci yang tidak ada di file memakai default.
     * Kalau file tidak ada sama sekali, kembalikan default.
     */
    public static GameConfig load(Path path) throws MapLoadException {
        Map<String, String> merged = new HashMap<>(DEFAULTS);
        if (path == null || !Files.exists(path)) {
            return new GameConfig(merged);
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            props.load(in);
        } catch (IOException e) {
            throw new MapLoadException("Gagal membaca konfigurasi " + path + ": " + e.getMessage(), e);
        }
        for (String key : props.stringPropertyNames()) {
            merged.put(key, props.getProperty(key).trim());
        }
        return new GameConfig(merged);
    }

    /**
     * Getter generik: parser menentukan tipe hasil.
     * Contoh: config.get("game.timerSeconds", Integer::parseInt, 300).
     */
    public <T> T get(String key, Function<String, T> parser, T fallback) {
        String raw = values.get(key);
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return parser.apply(raw);
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    public String getString(String key) {
        return values.get(key);
    }

    public Path getMapPath() {
        return Path.of(get(KEY_MAP_PATH, Function.identity(), DEFAULTS.get(KEY_MAP_PATH)));
    }

    public int getTimerSeconds() {
        return get(KEY_TIMER_SECONDS, Integer::parseInt, 300);
    }

    public double getSecurityDisableSeconds() {
        return get(KEY_SECURITY_DISABLE_SECONDS, Double::parseDouble, 6.0);
    }

    public double getSecurityWarningSeconds() {
        return get(KEY_SECURITY_WARNING_SECONDS, Double::parseDouble, 1.0);
    }

    public long getTickMillis() {
        return get(KEY_TICK_MILLIS, Long::parseLong, 50L);
    }
}
