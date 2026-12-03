package model.map;

import java.util.List;

import model.common.Position;
import model.block.Block;

/**
 * Hasil penelusuran area Explosion oleh GameMap.traceBlast().
 *
 * @param center    pusat ledakan (posisi bomb)
 * @param affected  petak yang menjadi bagian area Explosion, termasuk pusat.
 *                  Petak block dan Gate tertutup TIDAK termasuk (F03.2 poin 7, 9, 12).
 * @param blocksHit block yang menghentikan penyebaran di tiap arah (maks. 4).
 *                  Explosion milik modul Bomb memutuskan mana yang dihancurkan lewat
 *                  GameMap.destroyBlockAt().
 */
public record BlastTrace(Position center, List<Position> affected, List<Block> blocksHit) {

    public BlastTrace {
        affected = List.copyOf(affected);
        blocksHit = List.copyOf(blocksHit);
    }

    public boolean covers(Position p) {
        return affected.contains(p);
    }
}
