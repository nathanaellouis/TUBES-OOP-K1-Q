package model.map;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import model.common.Position;

/**
 * Grid dua dimensi generik berukuran tetap.
 *
 * Generics: Grid&lt;Tile&gt; untuk layout map, tapi kelas yang sama bisa dipakai
 * untuk Grid&lt;Boolean&gt; (peta "sudah dikunjungi" saat BFS) atau Grid&lt;Integer&gt;
 * (jarak pada PathFinder milik Enemy).
 *
 * Concurrency: sel disimpan di AtomicReferenceArray, sehingga penulisan satu sel
 * (misalnya DestructibleBlock diganti FloorTile oleh thread bomb) langsung
 * terlihat oleh thread lain (render, enemy) tanpa lock global.
 */
public class Grid<T> {

    private final int width;
    private final int height;
    private final AtomicReferenceArray<T> cells;

    public Grid(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Ukuran grid harus positif: " + width + "x" + height);
        }
        this.width = width;
        this.height = height;
        this.cells = new AtomicReferenceArray<>(width * height);
    }

    /** Membuat grid dan mengisi setiap sel dengan nilai yang sama. */
    public static <T> Grid<T> filled(int width, int height, T value) {
        Grid<T> grid = new Grid<>(width, height);
        for (int i = 0; i < width * height; i++) {
            grid.cells.set(i, value);
        }
        return grid;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public boolean inBounds(Position p) {
        return p != null && p.x() >= 0 && p.x() < width && p.y() >= 0 && p.y() < height;
    }

    public T get(Position p) {
        return cells.get(indexOf(p));
    }

    /** Versi aman: kosong kalau posisi di luar grid. */
    public Optional<T> find(Position p) {
        return inBounds(p) ? Optional.ofNullable(cells.get(indexOf(p))) : Optional.empty();
    }

    public void set(Position p, T value) {
        cells.set(indexOf(p), value);
    }

    /** Ganti isi sel hanya kalau isinya masih sama dengan expected (atomik). */
    public boolean replace(Position p, T expected, T value) {
        return cells.compareAndSet(indexOf(p), expected, value);
    }

    /** Tetangga ortogonal yang berada di dalam grid. */
    public List<Position> neighborsInBounds(Position p) {
        List<Position> result = new ArrayList<>(4);
        for (Position n : p.neighbors()) {
            if (inBounds(n)) {
                result.add(n);
            }
        }
        return result;
    }

    public void forEach(BiConsumer<Position, T> action) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Position p = new Position(x, y);
                action.accept(p, get(p));
            }
        }
    }

    /** Semua posisi yang isinya memenuhi predikat, urut baris lalu kolom. */
    public List<Position> positionsWhere(Predicate<? super T> predicate) {
        List<Position> result = new ArrayList<>();
        forEach((p, value) -> {
            if (predicate.test(value)) {
                result.add(p);
            }
        });
        return result;
    }

    private int indexOf(Position p) {
        if (!inBounds(p)) {
            throw new IndexOutOfBoundsException("Posisi " + p + " di luar grid " + width + "x" + height);
        }
        return p.y() * width + p.x();
    }
}
