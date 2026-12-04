package model.map;

import model.common.Updatable;

/**
 * Mekanisme lingkungan map yang berjalan seiring waktu (F00.2.7, F09.3.4).
 * Black Fortress punya SecuritySystem; map lain bisa menambah LavaCycle,
 * WaterChannel, dll. sebagai subkelas baru tanpa mengubah GameMap.
 */
public abstract class EnvironmentMechanism implements Updatable {

    private final String name;

    protected EnvironmentMechanism(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    /** Kembalikan ke kondisi awal map (dipakai saat Restart, F00.4). */
    public abstract void reset();
}
