package model.map;

/**
 * Observer pada pola Observer: pihak yang ingin tahu perubahan SecuritySystem.
 * Diimplementasikan oleh Gate dan LaserTrap. Bisa juga dipakai HudPanel untuk
 * menampilkan countdown keamanan tanpa mengubah SecuritySystem.
 *
 * Kontrak: implementasi harus cepat dan TIDAK boleh memanggil balik
 * SecuritySystem (callback dipanggil saat lock SecuritySystem dipegang).
 */
public interface SecurityListener {

    /** Switch diinjak: Gate terbuka, Laser Trap nonaktif. Juga dipanggil ulang saat switch diinjak lagi. */
    void onSecurityDisabled();

    /** Tersisa 1 detik sebelum keamanan aktif kembali: tampilkan peringatan. */
    void onSecurityWarning();

    /** Periode nonaktif selesai: Laser Trap aktif, Gate mulai menutup. */
    void onSecurityRestored();
}
