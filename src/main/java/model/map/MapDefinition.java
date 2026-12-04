package model.map;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import model.common.Position;

/**
 * Hasil mentah pembacaan file map, sebelum divalidasi dan sebelum dibangun
 * menjadi objek Tile. Immutable.
 *
 * Kenapa dipisah dari GameMap: MapLoader (baca file), MapValidator (cek aturan),
 * dan GameMap (objek permainan) masing-masing punya satu tanggung jawab (SRP).
 * Restart juga cukup membangun ulang GameMap dari definisi ini tanpa membaca file lagi.
 *
 * @param name            nama map, misal "Black Fortress"
 * @param rows            baris-baris layout, tiap karakter sesuai legenda F07.2
 * @param guaranteedDrops Power-Up yang pasti keluar dari Destructible Block tertentu
 */
public record MapDefinition(String name, List<String> rows, Map<Position, MapSymbol> guaranteedDrops) {

    public MapDefinition {
        rows = List.copyOf(rows);
        guaranteedDrops = Map.copyOf(guaranteedDrops);
    }

    public int height() {
        return rows.size();
    }

    /** Lebar baris pertama; MapValidator memastikan semua baris sama panjang. */
    public int width() {
        return rows.isEmpty() ? 0 : rows.get(0).length();
    }

    public boolean isRectangular() {
        int w = width();
        for (String row : rows) {
            if (row.length() != w) {
                return false;
            }
        }
        return true;
    }

    public boolean inBounds(Position p) {
        return p.y() >= 0 && p.y() < rows.size() && p.x() >= 0 && p.x() < rows.get(p.y()).length();
    }

    public char charAt(Position p) {
        return rows.get(p.y()).charAt(p.x());
    }

    /** Semua posisi yang berisi simbol tertentu, urut baris lalu kolom. */
    public List<Position> positionsOf(MapSymbol symbol) {
        List<Position> result = new ArrayList<>();
        for (int y = 0; y < rows.size(); y++) {
            String row = rows.get(y);
            for (int x = 0; x < row.length(); x++) {
                if (row.charAt(x) == symbol.getSymbol()) {
                    result.add(new Position(x, y));
                }
            }
        }
        return result;
    }

    public int count(MapSymbol symbol) {
        return positionsOf(symbol).size();
    }

    /** Power-Up yang diletakkan langsung di lantai map (simbol + f s r h). */
    public Map<Position, MapSymbol> placedPowerUps() {
        Map<Position, MapSymbol> result = new LinkedHashMap<>();
        for (MapSymbol s : MapSymbol.powerUps()) {
            for (Position p : positionsOf(s)) {
                result.put(p, s);
            }
        }
        return result;
    }
}
