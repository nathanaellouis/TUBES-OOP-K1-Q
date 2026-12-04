package model.map;

/** Kondisi Laser Trap. */
public enum LaserState {
    /** Memberi damage ke player di atasnya (maksimal 1x per player per periode aktif). */
    ACTIVE,
    /** Detik terakhir masa nonaktif; aman diinjak, tapi tampil '!' sebagai peringatan. */
    WARNING,
    /** Dimatikan oleh Switch; aman diinjak. */
    INACTIVE
}
