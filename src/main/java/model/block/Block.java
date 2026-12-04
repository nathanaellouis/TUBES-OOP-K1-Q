package model.block;

import model.common.Position;
import model.map.Tile;

/**
 * Block (F04): menghalangi pergerakan dan penyebaran Explosion.
 *
 * Atribut wajib F04.1: position (diwarisi dari Tile) dan active.
 * Subkelas cukup menjawab "bisa dihancurkan atau tidak" dan oleh bomb jenis apa.
 */
public abstract class Block extends Tile {

    private volatile boolean active = true;

    protected Block(Position position) {
        super(position);
    }

    public boolean isActive() {
        return active;
    }

    /** Block apa pun menghalangi jalan selama masih ada. */
    @Override
    public boolean isWalkable() {
        return false;
    }

    /** Block apa pun menghentikan Explosion (F03.2 poin 7, 8, 10). */
    @Override
    public boolean blocksExplosion() {
        return true;
    }

    @Override
    public boolean canHoldBomb() {
        return false;
    }

    /**
     * Apakah Explosion dari bomb ini dapat menghancurkan block?
     *
     * @param pumped true kalau Explosion berasal dari Pumped Bomb. Black Fortress
     *               tidak memakai Reinforced Block, tapi parameter ini membuat
     *               block jenis baru cukup override method ini (Open/Closed).
     */
    public abstract boolean isDestroyedBy(boolean pumped);

    /**
     * Tandai block hancur. Dipanggil oleh GameMap.destroyBlockAt, yang juga
     * mengganti sel di grid menjadi FloorTile.
     *
     * @return true kalau pemanggilan ini yang menghancurkan (bukan sudah hancur sebelumnya)
     */
    public synchronized boolean markDestroyed() {
        if (!active) {
            return false;
        }
        active = false;
        return true;
    }
}
