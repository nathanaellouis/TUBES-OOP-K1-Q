package model.common;

/**
 * Kelas dasar semua objek bergerak/aktif di map: Player, Bomb, Explosion,
 * Enemy, PowerUp.
 *
 * Field position dan active dibuat volatile karena dibaca dari beberapa thread
 * (render, enemy loop, bomb & map loop). Position sendiri immutable, jadi
 * mengganti referensinya sudah atomik.
 */
public abstract class Entity implements Renderable {

    private volatile Position position;
    private volatile boolean active = true;

    protected Entity(Position position) {
        if (position == null) {
            throw new IllegalArgumentException("Posisi entity tidak boleh null");
        }
        this.position = position;
    }

    public Position getPosition() {
        return position;
    }

    public void setPosition(Position position) {
        if (position == null) {
            throw new IllegalArgumentException("Posisi entity tidak boleh null");
        }
        this.position = position;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    /** Menandai entity selesai (mati, meledak, diambil) agar dibersihkan registry. */
    public void deactivate() {
        this.active = false;
    }
}
