package model.map;

import model.common.Position;
import model.common.Renderable;

/**
 * Kelas dasar setiap sel statis map: lantai, exit, switch, gate, laser trap,
 * dan block.
 *
 * Polymorphism: pemanggil (Player, Enemy, Explosion) cukup bertanya
 * tile.isWalkable() atau tile.blocksExplosion() tanpa perlu tahu jenis tile.
 * Menambah jenis tile baru (misal Water Tile) tidak mengubah kode pemanggil
 * (Open/Closed Principle).
 */
public abstract class Tile implements Renderable {

    private final Position position;

    protected Tile(Position position) {
        this.position = position;
    }

    public Position getPosition() {
        return position;
    }

    /** Bisa diinjak player dan enemy? */
    public abstract boolean isWalkable();

    /**
     * Menghentikan penyebaran Explosion? Kalau true, tile ini juga bukan bagian
     * dari area Explosion (F03.2 poin 7, 9, 12).
     */
    public abstract boolean blocksExplosion();

    /** Boleh dipasangi bomb? Default: sama dengan bisa diinjak. */
    public boolean canHoldBomb() {
        return isWalkable();
    }

    /** Simbol legenda tile ini dalam kondisi sekarang. */
    public abstract MapSymbol getMapSymbol();

    /**
     * Dipanggil saat seorang player MASUK ke tile ini (bukan setiap tick saat diam).
     * Default tidak melakukan apa-apa; SwitchTile meng-override.
     */
    public void onPlayerEnter() {
        // default: tidak ada efek
    }

    @Override
    public char getSymbol() {
        return getMapSymbol().getSymbol();
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "@" + position;
    }
}
