package model.enemy;

import core.GameWorld;
import java.util.Set;
import model.common.Position;

/** Strategy pattern untuk pola serangan boss. */
public interface AttackPattern {

    String getName();

    /** Boleh dipilih sekarang? (F05.3.1 poin 2: sesuai kondisi dan jangkauan) */
    boolean canUse(BossEnemy boss, GameWorld w);

    /** Petak yang akan terkena, dihitung sekali saat Warning dimulai (poin 5). */
    Set<Position> computeTargets(BossEnemy boss, GameWorld w, Position target);

    /** Lama serangan aktif setelah Warning, dalam detik. */
    double getDuration(int phase);

    /** Boss rentan 4 detik pertama cooldown setelah pola ini selesai? */
    boolean makesVulnerable();
}
