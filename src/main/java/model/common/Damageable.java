package model.common;

/**
 * Sesuatu yang bisa menerima damage: Player, NormalEnemy, BossEnemy.
 */
public interface Damageable {

    /**
     * Memberi damage.
     *
     * @return true kalau damage benar-benar diterapkan. Kembalikan false kalau
     *         objek sedang invulnerable, boss sedang tidak rentan, atau sudah mati.
     *         Nilai ini dipakai LaserTrap supaya pemain yang kebal tidak dianggap
     *         "sudah kena" pada periode aktif tersebut.
     */
    boolean takeDamage(int amount);

    boolean isAlive();
}
