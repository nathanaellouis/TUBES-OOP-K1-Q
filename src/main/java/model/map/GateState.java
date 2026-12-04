package model.map;

/**
 * Kondisi Gate.
 * CLOSING adalah tambahan dari rancangan M1: Gate sudah "diperintah" menutup,
 * tapi masih menunggu petaknya kosong (Aturan Umum Gate poin 5). Selama CLOSING,
 * Gate masih bersifat seperti OPEN.
 */
public enum GateState {
    OPEN,
    CLOSING,
    CLOSED
}
