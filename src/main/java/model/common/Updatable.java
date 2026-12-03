package model.common;

/**
 * Objek yang statusnya maju seiring waktu. Dipanggil oleh game loop
 * dengan selisih waktu sejak tick sebelumnya.
 *
 * Memakai delta time (bukan Thread.sleep / ScheduledExecutor per objek) supaya
 * Pause otomatis membekukan semua timer: kalau loop berhenti memanggil update,
 * waktu objek ikut berhenti.
 */
public interface Updatable {
    void update(double deltaSeconds);
}
