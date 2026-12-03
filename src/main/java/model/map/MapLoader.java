package model.map;

import exception.MapLoadException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import model.common.Position;

/**
 * Membaca file map teks menjadi MapDefinition, lalu (lewat loadMap) memvalidasi
 * dan membangun GameMap.
 *
 * Format file (lihat config/maps/black_fortress.txt):
 * <pre>
 * // komentar diawali dua garis miring
 * &#64;name Black Fortress
 * &#64;drop 2 5 r          &lt;- baris 2, kolom 5 (1-based seperti spesifikasi), Power-Up r
 * ##############
 * #P..D...L...X#
 * ...
 * </pre>
 * Spasi dan karakter '|' di dalam baris layout diabaikan, jadi layout boleh
 * ditulis rapat ("#P..") atau berspasi ("# P . .").
 */
public class MapLoader {

    private static final String COMMENT = "//";
    private static final String DIRECTIVE_NAME = "@name";
    private static final String DIRECTIVE_DROP = "@drop";

    private final MapValidator validator;

    public MapLoader() {
        this(new MapValidator());
    }

    public MapLoader(MapValidator validator) {
        this.validator = validator;
    }

    /**
     * Jalur lengkap untuk GameEngine: baca file, validasi, bangun GameMap.
     *
     * @throws InvalidMapException kalau map melanggar aturan F00.3
     * @throws MapLoadException    kalau file tidak bisa dibaca atau formatnya rusak
     */
    public GameMap loadMap(Path path, GameConfig config) throws MapLoadException {
        MapDefinition definition = load(path);
        validator.validate(definition);
        return GameMap.fromDefinition(definition, config);
    }

    /** Baca file menjadi MapDefinition tanpa validasi aturan permainan. */
    public MapDefinition load(Path path) throws MapLoadException {
        if (path == null || !Files.isRegularFile(path)) {
            throw new MapLoadException("File map tidak ditemukan: " + path);
        }
        List<String> lines;
        try {
            lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new MapLoadException("Gagal membaca file map " + path + ": " + e.getMessage(), e);
        }
        String fallbackName = path.getFileName().toString().replaceFirst("\\.[^.]+$", "");
        return parse(fallbackName, lines);
    }

    /** Parse dari daftar baris (dipakai juga oleh test dan Map Maker). */
    public MapDefinition parse(String fallbackName, List<String> lines) throws MapLoadException {
        String name = fallbackName;
        List<String> rows = new ArrayList<>();
        Map<Position, MapSymbol> drops = new LinkedHashMap<>();

        for (int i = 0; i < lines.size(); i++) {
            int lineNo = i + 1;
            String raw = lines.get(i).strip();
            if (raw.isEmpty() || raw.startsWith(COMMENT)) {
                continue;
            }
            if (raw.startsWith(DIRECTIVE_NAME)) {
                name = raw.substring(DIRECTIVE_NAME.length()).strip();
                continue;
            }
            if (raw.startsWith(DIRECTIVE_DROP)) {
                parseDrop(raw, lineNo, drops);
                continue;
            }
            if (raw.startsWith("@")) {
                throw new MapLoadException("Baris " + lineNo + ": directive tidak dikenal '" + raw + "'");
            }
            rows.add(parseRow(raw, lineNo, rows.size() + 1));
        }
        if (rows.isEmpty()) {
            throw new MapLoadException("File map tidak berisi layout");
        }
        return new MapDefinition(name, rows, drops);
    }

    private String parseRow(String raw, int lineNo, int rowNo) throws MapLoadException {
        StringBuilder row = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (Character.isWhitespace(c) || c == '|') {
                continue;
            }
            Optional<MapSymbol> symbol = MapSymbol.fromChar(c);
            if (symbol.isEmpty()) {
                throw new MapLoadException("Baris " + lineNo + " (baris map " + rowNo
                        + "): karakter '" + c + "' tidak ada di legenda");
            }
            if (symbol.get().getCategory() == MapSymbol.Category.RUNTIME_ONLY) {
                throw new MapLoadException("Baris " + lineNo + ": simbol '" + c + "' ("
                        + symbol.get().getDescription() + ") hanya muncul saat permainan, tidak boleh di file map");
            }
            row.append(c);
        }
        return row.toString();
    }

    private void parseDrop(String raw, int lineNo, Map<Position, MapSymbol> drops) throws MapLoadException {
        String[] parts = raw.split("\\s+");
        if (parts.length != 4 || parts[3].length() != 1) {
            throw new MapLoadException("Baris " + lineNo + ": format @drop adalah '@drop <baris> <kolom> <simbol>'");
        }
        int row;
        int col;
        try {
            row = Integer.parseInt(parts[1]);
            col = Integer.parseInt(parts[2]);
        } catch (NumberFormatException e) {
            throw new MapLoadException("Baris " + lineNo + ": baris/kolom @drop harus angka", e);
        }
        MapSymbol symbol = MapSymbol.fromChar(parts[3].charAt(0))
                .filter(MapSymbol::isPowerUp)
                .orElseThrow(() -> new MapLoadException(
                        "Baris " + lineNo + ": '" + parts[3] + "' bukan simbol Power-Up (+ f s r h)"));
        // File memakai 1-based seperti tabel spesifikasi; internal 0-based.
        Position p = new Position(col - 1, row - 1);
        if (drops.putIfAbsent(p, symbol) != null) {
            throw new MapLoadException("Baris " + lineNo + ": @drop ganda pada baris " + row + " kolom " + col);
        }
    }
}
