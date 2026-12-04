package model.common;

import java.util.List;

/**
 * Pandangan read-only modul Map terhadap entity yang sedang berada di map.
 *
 * Modul Map perlu tahu dua hal yang datanya dimiliki modul lain:
 * apakah sebuah tile sedang ditempati (supaya Gate menunda penutupan) dan
 * player mana yang berdiri di atas LaserTrap. Daripada Map bergantung langsung
 * ke Player/Enemy/Bomb/GameWorld, Map bergantung ke interface ini dan
 * GameWorld yang mengimplementasikannya (Dependency Inversion Principle).
 */
public interface OccupancyView {

    /** True kalau ada player, enemy, atau bomb aktif pada posisi ini. */
    boolean isOccupied(Position position);

    /** Player aktif yang berdiri pada posisi ini (0, 1, atau 2 saat co-op). */
    List<? extends Damageable> playersAt(Position position);

    /** OccupancyView kosong, berguna untuk test atau sebelum world siap. */
    OccupancyView EMPTY = new OccupancyView() {
        @Override
        public boolean isOccupied(Position position) {
            return false;
        }

        @Override
        public List<? extends Damageable> playersAt(Position position) {
            return List.of();
        }
    };
}
