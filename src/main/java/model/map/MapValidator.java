package model.map;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import model.common.Position;
import exception.InvalidMapException;

/**
 * Memeriksa MapDefinition terhadap aturan F00.3 dan F07.1.
 *
 * Setiap aturan adalah objek MapRule terpisah. Validator mengumpulkan semua
 * pelanggaran, lalu melempar InvalidMapException sekali dengan daftar lengkap.
 * Menambah aturan baru (misalnya untuk Map Maker) cukup withRule(...), tanpa
 * mengubah aturan yang sudah ada (Open/Closed Principle).
 */
public class MapValidator {

    /** Satu aturan validasi. Menambahkan pesan ke violations kalau dilanggar. */
    @FunctionalInterface
    public interface MapRule {
        void check(MapDefinition map, List<String> violations);
    }

    /**
     * Simbol yang tidak bisa dilewati sama sekali saat analisis jalur.
     * Destructible Block dianggap bisa dilewati karena bisa dihancurkan bomb.
     */
    private static final Set<MapSymbol> PERMANENT_WALLS = EnumSet.of(MapSymbol.INDESTRUCTIBLE_BLOCK);

    private final List<MapRule> rules = new ArrayList<>();

    /** Aturan ukuran (F00.3.1) selalu dijalankan paling awal di findViolations, di luar daftar ini. */
    public MapValidator() {
        rules.add(MapValidator::checkSupportedTerrain);
        rules.add(MapValidator::checkSpawnCounts);
        rules.add(MapValidator::checkBorder);
        rules.add(MapValidator::checkRequiredBlocks);
        rules.add(MapValidator::checkGatesStartClosed);
        rules.add(MapValidator::checkSwitchForGates);
        rules.add(MapValidator::checkDrops);
        rules.add(MapValidator::checkRemoteDetonator);
        rules.add(MapValidator::checkReachability);
    }

    public MapValidator withRule(MapRule rule) {
        rules.add(rule);
        return this;
    }

    public List<MapRule> getRules() {
        return Collections.unmodifiableList(rules);
    }

    /** Validasi dan lempar exception kalau ada pelanggaran. */
    public void validate(MapDefinition map) throws InvalidMapException {
        List<String> violations = findViolations(map);
        if (!violations.isEmpty()) {
            throw new InvalidMapException(violations);
        }
    }

    /** Validasi tanpa exception, berguna untuk Map Maker yang ingin menampilkan daftar masalah. */
    public List<String> findViolations(MapDefinition map) {
        List<String> violations = new ArrayList<>();
        // Ukuran harus benar dulu; aturan lain mengasumsikan grid persegi panjang 14x10.
        checkSize(map, violations);
        if (!violations.isEmpty()) {
            return violations;
        }
        for (MapRule rule : rules) {
            rule.check(map, violations);
        }
        return violations;
    }

    // ------------------------------------------------------------------ aturan

    /** F00.3.1 / F07.1.1: ukuran 14 x 10. */
    static void checkSize(MapDefinition map, List<String> v) {
        if (map.height() != GameConfig.MAP_HEIGHT) {
            v.add("Map harus " + GameConfig.MAP_HEIGHT + " baris, ditemukan " + map.height());
        }
        for (int y = 0; y < map.height(); y++) {
            int len = map.rows().get(y).length();
            if (len != GameConfig.MAP_WIDTH) {
                v.add("Baris map " + (y + 1) + " harus " + GameConfig.MAP_WIDTH + " kolom, ditemukan " + len);
            }
        }
    }

    /** Kelompok K1-Q hanya mengimplementasikan Black Fortress (F07.1.6). */
    static void checkSupportedTerrain(MapDefinition map, List<String> v) {
        for (MapSymbol s : EnumSet.of(MapSymbol.REINFORCED_BLOCK, MapSymbol.WATER, MapSymbol.LAVA, MapSymbol.ICE)) {
            int n = map.count(s);
            if (n > 0) {
                v.add(s.getDescription() + " '" + s.getSymbol() + "' (" + n
                        + " petak) tidak didukung; map kelompok ini adalah Black Fortress");
            }
        }
    }

    /** F00.3.2: tepat 1 Player, 5 Normal Enemy, 1 Boss, 1 Exit. */
    static void checkSpawnCounts(MapDefinition map, List<String> v) {
        expectCount(map, MapSymbol.PLAYER, 1, v);
        expectCount(map, MapSymbol.NORMAL_ENEMY, GameConfig.NORMAL_ENEMY_SPAWN_COUNT, v);
        expectCount(map, MapSymbol.BOSS, 1, v);
        expectCount(map, MapSymbol.EXIT, 1, v);
        // F00.3.4: titik spawn selalu di petak yang bisa dilalui dan tidak saling
        // menempati, karena format satu-karakter-per-petak menjamin hal itu dan
        // GameMap meletakkan FloorTile di bawah setiap simbol spawn.
    }

    /** Tepi map harus Indestructible Block agar entity tidak keluar batas. */
    static void checkBorder(MapDefinition map, List<String> v) {
        int w = map.width();
        int h = map.height();
        List<Position> broken = new ArrayList<>();
        for (int x = 0; x < w; x++) {
            addIfNotWall(map, new Position(x, 0), broken);
            addIfNotWall(map, new Position(x, h - 1), broken);
        }
        for (int y = 1; y < h - 1; y++) {
            addIfNotWall(map, new Position(0, y), broken);
            addIfNotWall(map, new Position(w - 1, y), broken);
        }
        for (Position p : broken) {
            v.add("Tepi map " + p.toDisplayString() + " harus Indestructible Block '#'");
        }
    }

    /** F07.1.3: ada Indestructible Block dan Destructible Block. */
    static void checkRequiredBlocks(MapDefinition map, List<String> v) {
        if (map.count(MapSymbol.DESTRUCTIBLE_BLOCK) == 0) {
            v.add("Map harus memiliki minimal satu Destructible Block 'D'");
        }
        if (map.count(MapSymbol.INDESTRUCTIBLE_BLOCK) == 0) {
            v.add("Map harus memiliki Indestructible Block '#'");
        }
    }

    /** Aturan Umum Gate poin 2: seluruh Gate dimulai CLOSED. */
    static void checkGatesStartClosed(MapDefinition map, List<String> v) {
        for (Position p : map.positionsOf(MapSymbol.GATE_OPEN)) {
            v.add("Gate " + p.toDisplayString() + " ditulis 'g' (OPEN); seluruh Gate harus dimulai CLOSED 'G'");
        }
    }

    /** Gate tanpa Switch tidak akan pernah terbuka. */
    static void checkSwitchForGates(MapDefinition map, List<String> v) {
        int gates = map.count(MapSymbol.GATE_CLOSED) + map.count(MapSymbol.GATE_OPEN);
        if (gates > 0 && map.count(MapSymbol.SWITCH) == 0) {
            v.add("Map memiliki " + gates + " Gate tetapi tidak ada Switch untuk membukanya");
        }
    }

    /** @drop hanya boleh menunjuk Destructible Block. */
    static void checkDrops(MapDefinition map, List<String> v) {
        for (Map.Entry<Position, MapSymbol> e : map.guaranteedDrops().entrySet()) {
            Position p = e.getKey();
            if (!map.inBounds(p)) {
                v.add("@drop " + p.toDisplayString() + " berada di luar map");
            } else if (map.charAt(p) != MapSymbol.DESTRUCTIBLE_BLOCK.getSymbol()) {
                v.add("@drop " + p.toDisplayString() + " harus menunjuk Destructible Block 'D', bukan '"
                        + map.charAt(p) + "'");
            }
        }
    }

    /** F06.3.9: minimal satu Remote Detonator dijamin ada. */
    static void checkRemoteDetonator(MapDefinition map, List<String> v) {
        boolean placed = map.count(MapSymbol.POWERUP_REMOTE) > 0;
        boolean dropped = map.guaranteedDrops().containsValue(MapSymbol.POWERUP_REMOTE);
        if (!placed && !dropped) {
            v.add("Map harus menjamin minimal satu Remote Detonator: letakkan 'r' di lantai "
                    + "atau tambahkan '@drop <baris> <kolom> r' pada sebuah Destructible Block");
        }
    }

    /**
     * F00.3.5-6: Player bisa mencapai area boss, pintu keluar, setiap Normal Enemy,
     * dan Remote Detonator jaminan.
     *
     * Dua tahap BFS dari titik spawn Player:
     *  1. Gate dianggap dinding. Kalau ada Switch yang tercapai, Gate bisa dibuka.
     *  2. Ulangi BFS dengan Gate dianggap bisa dilewati.
     * Batasan: analisis ini tidak menghitung apakah 6 detik cukup untuk berjalan
     * dari Switch ke Gate; pada Black Fortress jaraknya 3 petak, jauh di bawah batas.
     */
    static void checkReachability(MapDefinition map, List<String> v) {
        List<Position> players = map.positionsOf(MapSymbol.PLAYER);
        if (players.size() != 1) {
            return; // sudah dilaporkan checkSpawnCounts
        }
        Position start = players.get(0);

        Grid<Boolean> reached = bfs(map, start, false);
        boolean switchReachable = map.positionsOf(MapSymbol.SWITCH).stream().anyMatch(reached::get);
        if (switchReachable) {
            reached = bfs(map, start, true);
        }

        requireReachable(map, reached, MapSymbol.BOSS, "area Boss", v);
        requireReachable(map, reached, MapSymbol.EXIT, "pintu keluar", v);
        requireReachable(map, reached, MapSymbol.NORMAL_ENEMY, "spawn Normal Enemy", v);
        requireReachable(map, reached, MapSymbol.POWERUP_REMOTE, "Remote Detonator", v);
        for (Position p : map.guaranteedDrops().keySet()) {
            if (map.inBounds(p) && !reached.get(p)) {
                v.add("Power-Up jaminan di " + p.toDisplayString() + " tidak bisa dicapai Player");
            }
        }
    }

    // ---------------------------------------------------------------- helper

    private static Grid<Boolean> bfs(MapDefinition map, Position start, boolean gatesOpen) {
        Grid<Boolean> visited = Grid.filled(map.width(), map.height(), Boolean.FALSE);
        Deque<Position> queue = new ArrayDeque<>();
        visited.set(start, Boolean.TRUE);
        queue.add(start);
        while (!queue.isEmpty()) {
            Position cur = queue.poll();
            for (Position next : visited.neighborsInBounds(cur)) {
                if (!visited.get(next) && isPassable(map.charAt(next), gatesOpen)) {
                    visited.set(next, Boolean.TRUE);
                    queue.add(next);
                }
            }
        }
        return visited;
    }

    private static boolean isPassable(char c, boolean gatesOpen) {
        MapSymbol s = MapSymbol.fromChar(c).orElse(MapSymbol.INDESTRUCTIBLE_BLOCK);
        if (PERMANENT_WALLS.contains(s)) {
            return false;
        }
        if (s == MapSymbol.GATE_CLOSED || s == MapSymbol.GATE_OPEN) {
            return gatesOpen;
        }
        return true;
    }

    private static void requireReachable(MapDefinition map, Grid<Boolean> reached, MapSymbol target,
                                         String label, List<String> v) {
        Set<Position> unreachable = new HashSet<>();
        for (Position p : map.positionsOf(target)) {
            if (!reached.get(p)) {
                unreachable.add(p);
            }
        }
        for (Position p : unreachable) {
            v.add("Player tidak memiliki jalur ke " + label + " " + p.toDisplayString());
        }
    }

    private static void expectCount(MapDefinition map, MapSymbol symbol, int expected, List<String> v) {
        int actual = map.count(symbol);
        if (actual != expected) {
            v.add("Jumlah " + symbol.getDescription() + " '" + symbol.getSymbol() + "' harus "
                    + expected + ", ditemukan " + actual);
        }
    }

    private static void addIfNotWall(MapDefinition map, Position p, List<Position> broken) {
        if (map.charAt(p) != MapSymbol.INDESTRUCTIBLE_BLOCK.getSymbol()) {
            broken.add(p);
        }
    }
}
