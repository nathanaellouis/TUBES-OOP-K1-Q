package model.common;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * Wadah thread-safe untuk sekumpulan entity sejenis, misalnya
 * EntityRegistry&lt;Enemy&gt;, EntityRegistry&lt;Bomb&gt;, EntityRegistry&lt;Explosion&gt;.
 *
 * Kenapa CopyOnWriteArrayList: pola aksesnya banyak baca (render tiap frame,
 * cek tabrakan tiap tick) dan jarang tulis (bomb dipasang, enemy mati).
 * Iterasi tidak pernah melempar ConcurrentModificationException walaupun
 * thread lain sedang menambah/menghapus, karena iterator memakai snapshot.
 *
 * @param <T> jenis entity; bound "extends Entity" menjamin ada getPosition()/isActive()
 */
public class EntityRegistry<T extends Entity> {

    private final List<T> items = new CopyOnWriteArrayList<>();

    public void add(T entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Entity null tidak boleh didaftarkan");
        }
        items.add(entity);
    }

    public void addAll(Collection<? extends T> entities) {
        for (T e : entities) {
            add(e);
        }
    }

    public boolean remove(T entity) {
        return items.remove(entity);
    }

    /** Snapshot read-only; aman diiterasi walau registry berubah. */
    public List<T> getAll() {
        return List.copyOf(items);
    }

    public List<T> getActive() {
        return filter(Entity::isActive);
    }

    public List<T> filter(Predicate<? super T> predicate) {
        List<T> result = new ArrayList<>();
        for (T e : items) {
            if (predicate.test(e)) {
                result.add(e);
            }
        }
        return result;
    }

    /** Entity aktif pada posisi tertentu (bisa lebih dari satu, misalnya 2 player co-op). */
    public List<T> at(Position position) {
        return filter(e -> e.isActive() && e.getPosition().equals(position));
    }

    public Optional<T> firstAt(Position position) {
        return items.stream()
                .filter(e -> e.isActive() && e.getPosition().equals(position))
                .findFirst();
    }

    public boolean anyAt(Position position) {
        return firstAt(position).isPresent();
    }

    /** Ambil subtipe tertentu, misalnya registry.ofType(RemoteBomb.class). */
    public <S extends T> List<S> ofType(Class<S> type) {
        List<S> result = new ArrayList<>();
        for (T e : items) {
            if (type.isInstance(e)) {
                result.add(type.cast(e));
            }
        }
        return result;
    }

    /** Hapus entity yang sudah tidak aktif. Mengembalikan jumlah yang dihapus. */
    public int removeInactive() {
        List<T> dead = filter(e -> !e.isActive());
        items.removeAll(dead);
        return dead.size();
    }

    public int size() {
        return items.size();
    }

    public int activeCount() {
        return getActive().size();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public void clear() {
        items.clear();
    }
}
