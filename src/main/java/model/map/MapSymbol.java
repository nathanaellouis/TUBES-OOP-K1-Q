package model.map;

import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Legenda map sesuai F07.2. Satu sumber kebenaran untuk karakter map:
 * MapLoader membaca karakter lewat enum ini, View menampilkan simbol dari enum ini.
 */
public enum MapSymbol {
    INDESTRUCTIBLE_BLOCK('#', "Indestructible Block", Category.TERRAIN),
    DESTRUCTIBLE_BLOCK('D', "Destructible Block", Category.TERRAIN),
    REINFORCED_BLOCK('R', "Reinforced Block", Category.TERRAIN),
    WALKABLE('.', "Walkable Space", Category.TERRAIN),

    PLAYER('P', "Player", Category.SPAWN),
    NORMAL_ENEMY('E', "Normal Enemy", Category.SPAWN),
    BOSS('B', "Boss", Category.SPAWN),
    EXIT('X', "Exit", Category.TERRAIN),

    WATER('W', "Water Tile", Category.TERRAIN),
    SWITCH('S', "Switch", Category.TERRAIN),
    GATE_CLOSED('G', "Gate CLOSED", Category.TERRAIN),
    GATE_OPEN('g', "Gate OPEN", Category.TERRAIN),
    LAVA('H', "Lava Tile", Category.TERRAIN),
    ICE('I', "Ice Tile", Category.TERRAIN),
    LASER_TRAP('L', "Laser Trap", Category.TERRAIN),

    EXPLOSION('*', "Explosion", Category.RUNTIME_ONLY),
    WARNING('!', "Warning", Category.RUNTIME_ONLY),

    POWERUP_BOMB_UP('+', "Power-Up Bomb Up", Category.POWER_UP),
    POWERUP_FIRE_UP('f', "Power-Up Fire Up", Category.POWER_UP),
    POWERUP_SPEED_UP('s', "Power-Up Speed Up", Category.POWER_UP),
    POWERUP_REMOTE('r', "Power-Up Remote Detonator", Category.POWER_UP),
    POWERUP_HEART('h', "Power-Up Heart", Category.POWER_UP);

    /** Pengelompokan simbol, dipakai loader dan validator. */
    public enum Category {
        /** Membentuk tile statis map. */
        TERRAIN,
        /** Titik spawn; tile di bawahnya berupa lantai. */
        SPAWN,
        /** Item yang diletakkan di atas lantai. */
        POWER_UP,
        /** Hanya muncul saat permainan berjalan, tidak boleh ada di file map. */
        RUNTIME_ONLY
    }

    private static final Map<Character, MapSymbol> BY_CHAR = new HashMap<>();

    static {
        for (MapSymbol s : values()) {
            BY_CHAR.put(s.symbol, s);
        }
    }

    private final char symbol;
    private final String description;
    private final Category category;

    MapSymbol(char symbol, String description, Category category) {
        this.symbol = symbol;
        this.description = description;
        this.category = category;
    }

    public char getSymbol() {
        return symbol;
    }

    public String getDescription() {
        return description;
    }

    public Category getCategory() {
        return category;
    }

    public boolean isPowerUp() {
        return category == Category.POWER_UP;
    }

    public boolean isSpawn() {
        return category == Category.SPAWN;
    }

    public static Optional<MapSymbol> fromChar(char c) {
        return Optional.ofNullable(BY_CHAR.get(c));
    }

    public static Set<MapSymbol> powerUps() {
        Set<MapSymbol> result = EnumSet.noneOf(MapSymbol.class);
        for (MapSymbol s : values()) {
            if (s.isPowerUp()) {
                result.add(s);
            }
        }
        return Collections.unmodifiableSet(result);
    }
}
