package model.common;

import java.util.ArrayList;
import java.util.List;

/**
 * Posisi pada grid map. Immutable (record), jadi aman dibagikan antar-thread
 * tanpa sinkronisasi.
 *
 * Konvensi: x = kolom (0..lebar-1), y = baris (0..tinggi-1), keduanya 0-based.
 * Spesifikasi menulis koordinat 1-based (baris, kolom); pakai
 * {@link #toDisplayString()} untuk menampilkan versi spesifikasi.
 */
public record Position(int x, int y) {

    public Position translate(Direction direction) {
        return new Position(x + direction.dx(), y + direction.dy());
    }

    public Position translate(Direction direction, int steps) {
        return new Position(x + direction.dx() * steps, y + direction.dy() * steps);
    }

    public int manhattanDistance(Position other) {
        return Math.abs(x - other.x) + Math.abs(y - other.y);
    }

    /** Empat tetangga ortogonal, belum dicek terhadap batas map. */
    public List<Position> neighbors() {
        List<Position> result = new ArrayList<>(4);
        for (Direction d : Direction.values()) {
            result.add(translate(d));
        }
        return result;
    }

    public boolean sameRow(Position other) {
        return y == other.y;
    }

    public boolean sameColumn(Position other) {
        return x == other.x;
    }

    /** Format seperti tabel di spesifikasi: (baris, kolom), 1-based. */
    public String toDisplayString() {
        return "(baris " + (y + 1) + ", kolom " + (x + 1) + ")";
    }
}
