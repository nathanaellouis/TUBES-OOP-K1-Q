package model.enemy;

import java.util.List;
import java.util.Random;
import model.common.Position;

/** Boss pertama Black Fortress (F05.3.6): 4 health, 250 skor, Missile Barrage dan Laser Sweep. */
public class Cerberus extends BossEnemy {

    public static final int HEALTH = 4;
    public static final int SCORE = 250;

    private final List<AttackPattern> patterns = List.of(new MissileBarrage(), new LaserSweep());

    public Cerberus(Position spawn, Random rng) {
        super(spawn, HEALTH, SCORE, rng);
    }

    /** Fase 2 tetap memakai kedua pola; yang berubah jumlah misil dan lebar laser. */
    @Override
    protected List<AttackPattern> getAvailablePatterns() {
        return patterns;
    }

    @Override
    public String getSpriteKey() {
        return "boss_cerberus";
    }
}
