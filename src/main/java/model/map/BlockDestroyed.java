package model.map;

import java.util.Optional;

import model.common.Position;

/**
 * Laporan satu block yang baru saja hancur.
 *
 * @param position       petak block, sekarang sudah menjadi FloorTile
 * @param guaranteedDrop Power-Up jaminan dari file map, atau null kalau tidak ada.
 *                       Kalau null, PowerUpFactory menjalankan peluang acak 30%.
 */
public record BlockDestroyed(Position position, MapSymbol guaranteedDrop) {

    public Optional<MapSymbol> drop() {
        return Optional.ofNullable(guaranteedDrop);
    }
}
