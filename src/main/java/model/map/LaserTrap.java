package model.map;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import model.common.Damageable;
import model.common.OccupancyView;
import model.common.Position;

/**
 * Laser Trap ('L'), observer dari SecuritySystem.
 *
 * - Mulai ACTIVE (F07.3.5 poin 4).
 * - Selama ACTIVE, player yang berdiri di petaknya kena 1 damage,
 *   maksimal sekali per player per periode aktif (poin 9).
 * - Periode aktif baru dimulai setiap kali keamanan pulih (onSecurityRestored),
 *   jadi daftar hitThisPeriod dikosongkan di sana.
 *
 * hitThisPeriod berbentuk Set&lt;Damageable&gt; (bukan Set&lt;Player&gt; seperti di
 * rancangan M1) supaya modul Map tidak bergantung ke kelas Player. Saat co-op,
 * set ini memastikan P1 dan P2 masing-masing bisa kena satu kali.
 */
public class LaserTrap extends Tile implements SecurityListener, ReactiveTile {

    private static final int DAMAGE = 1;

    private volatile LaserState state = LaserState.ACTIVE;
    private final Set<Damageable> hitThisPeriod = ConcurrentHashMap.newKeySet();

    public LaserTrap(Position position) {
        super(position);
    }

    public LaserState getState() {
        return state;
    }

    public boolean isActive() {
        return state == LaserState.ACTIVE;
    }

    /** Untuk pengujian/HUD: apakah target ini sudah kena pada periode aktif sekarang. */
    public boolean hasHit(Damageable target) {
        return hitThisPeriod.contains(target);
    }

    @Override
    public boolean isWalkable() {
        return true;
    }

    @Override
    public boolean blocksExplosion() {
        return false;
    }

    @Override
    public void onSecurityDisabled() {
        state = LaserState.INACTIVE;
    }

    @Override
    public void onSecurityWarning() {
        state = LaserState.WARNING;
    }

    @Override
    public synchronized void onSecurityRestored() {
        hitThisPeriod.clear();
        state = LaserState.ACTIVE;
    }

    @Override
    public synchronized void tick(OccupancyView occupancy) {
        if (state != LaserState.ACTIVE) {
            return;
        }
        for (Damageable target : occupancy.playersAt(getPosition())) {
            if (!target.isAlive() || hitThisPeriod.contains(target)) {
                continue;
            }
            // Hanya dicatat kalau damage benar-benar masuk. Player yang sedang
            // invulnerable tidak dianggap "sudah kena", sesuai F01.2.2 poin 3.
            if (target.takeDamage(DAMAGE)) {
                hitThisPeriod.add(target);
            }
        }
    }

    @Override
    public synchronized void resetState() {
        hitThisPeriod.clear();
        state = LaserState.ACTIVE;
    }

    @Override
    public MapSymbol getMapSymbol() {
        return switch (state) {
            case ACTIVE -> MapSymbol.LASER_TRAP;
            case WARNING -> MapSymbol.WARNING;
            case INACTIVE -> MapSymbol.WALKABLE;
        };
    }

    @Override
    public String getSpriteKey() {
        return switch (state) {
            case ACTIVE -> "laser_active";
            case WARNING -> "laser_warning";
            case INACTIVE -> "laser_inactive";
        };
    }
}
