package model.map;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Subject pada pola Observer untuk mekanisme Black Fortress (F07.3.5).
 *
 * Alur waktu setelah Switch diinjak (default 6 detik, peringatan 1 detik):
 * <pre>
 *  t=0s   trigger()  -> DISABLED  -> onSecurityDisabled  (Gate OPEN, Laser INACTIVE)
 *  t=5s              -> WARNING   -> onSecurityWarning   (Laser tampil '!')
 *  t=6s              -> ARMED     -> onSecurityRestored  (Laser ACTIVE, Gate CLOSING)
 * </pre>
 * Menginjak Switch lagi sebelum t=6s mengulang hitungan dari 0 (poin 8).
 *
 * Kenapa Observer: SwitchTile tidak perlu tahu ada berapa Gate dan LaserTrap,
 * dan Gate/LaserTrap tidak perlu tahu siapa yang menyalakan alarm. Menambah
 * pendengar baru (misal HUD countdown) cukup addListener().
 *
 * Concurrency: trigger() dipanggil dari thread aksi player, update() dari thread
 * Bomb &amp; Map loop. Keduanya synchronized pada objek ini, sehingga fase dan
 * sisa waktu tidak pernah balapan. Listener dipanggil di dalam lock supaya urutan
 * notifikasi selalu sama dengan urutan perubahan fase; karena itu listener
 * tidak boleh memanggil balik SecuritySystem (lihat kontrak SecurityListener).
 */
public class SecuritySystem extends EnvironmentMechanism {

    private static final Logger LOG = System.getLogger(SecuritySystem.class.getName());

    /** Fase sistem keamanan. ARMED = kondisi normal (Gate tertutup, Laser aktif). */
    public enum Phase {
        ARMED,
        DISABLED,
        WARNING
    }

    private final double disableDuration;
    private final double warningDuration;
    private final List<SecurityListener> listeners = new CopyOnWriteArrayList<>();

    private Phase phase = Phase.ARMED;
    private double remaining = 0.0;
    private int activationCount = 0;

    public SecuritySystem() {
        this(6.0, 1.0);
    }

    public SecuritySystem(double disableDuration, double warningDuration) {
        super("SecuritySystem");
        if (disableDuration <= 0 || warningDuration < 0 || warningDuration >= disableDuration) {
            throw new IllegalArgumentException(
                    "Durasi tidak valid: disable=" + disableDuration + ", warning=" + warningDuration);
        }
        this.disableDuration = disableDuration;
        this.warningDuration = warningDuration;
    }

    public void addListener(SecurityListener listener) {
        listeners.add(listener);
    }

    public void removeListener(SecurityListener listener) {
        listeners.remove(listener);
    }

    public void clearListeners() {
        listeners.clear();
    }

    public int listenerCount() {
        return listeners.size();
    }

    /** Dipanggil SwitchTile ketika player masuk ke petak Switch. */
    public synchronized void trigger() {
        remaining = disableDuration;
        phase = Phase.DISABLED;
        activationCount++;
        LOG.log(Level.INFO, "Switch diinjak (aktivasi ke-{0}): keamanan nonaktif {1} detik",
                activationCount, disableDuration);
        fire(SecurityListener::onSecurityDisabled);
    }

    @Override
    public synchronized void update(double deltaSeconds) {
        if (phase == Phase.ARMED || deltaSeconds <= 0) {
            return;
        }
        remaining -= deltaSeconds;

        // Dicek berurutan, sehingga delta besar yang melompati dua batas
        // tetap menghasilkan WARNING lalu RESTORED, tidak ada yang terlewat.
        if (phase == Phase.DISABLED && remaining <= warningDuration) {
            phase = Phase.WARNING;
            LOG.log(Level.DEBUG, "Peringatan: Laser Trap aktif kembali dalam {0} detik", warningDuration);
            fire(SecurityListener::onSecurityWarning);
        }
        if (phase == Phase.WARNING && remaining <= 0) {
            phase = Phase.ARMED;
            remaining = 0;
            LOG.log(Level.INFO, "Keamanan aktif kembali: Laser Trap ON, Gate mulai menutup");
            fire(SecurityListener::onSecurityRestored);
        }
    }

    @Override
    public synchronized void reset() {
        phase = Phase.ARMED;
        remaining = 0;
        activationCount = 0;
    }

    public synchronized Phase getPhase() {
        return phase;
    }

    /** Sisa detik sampai keamanan aktif kembali; 0 kalau sedang ARMED. Berguna untuk HUD. */
    public synchronized double getRemainingSeconds() {
        return Math.max(0, remaining);
    }

    public synchronized int getActivationCount() {
        return activationCount;
    }

    private void fire(Consumer<SecurityListener> event) {
        for (SecurityListener l : listeners) {
            event.accept(l);
        }
    }
}
