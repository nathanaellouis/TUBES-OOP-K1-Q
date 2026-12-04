package model.map;

import model.common.OccupancyView;

/**
 * Tile yang perlu memeriksa isi petaknya setiap tick:
 * Gate (menunda penutupan selama petak terisi) dan LaserTrap (memberi damage
 * ke player yang berdiri di atasnya).
 */
public interface ReactiveTile {

    void tick(OccupancyView occupancy);

    /** Kembali ke kondisi awal map. */
    void resetState();
}
