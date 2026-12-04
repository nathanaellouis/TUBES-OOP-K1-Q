package model.enemy;

import core.GameWorld;
import java.util.LinkedHashSet;
import java.util.Set;
import model.common.Direction;
import model.common.Position;
import model.map.GameMap;

/** Bagian bersama keempat pola: nama, durasi, dan penelusuran garis yang berhenti di Block. */
public abstract class AbstractAttackPattern implements AttackPattern {

    private final String name;
    private final double duration;

    protected AbstractAttackPattern(String name, double duration) {
        this.name = name;
        this.duration = duration;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public double getDuration(int phase) {
        return duration;
    }

    /** Cerberus dan Altair rentan setelah semua polanya (F05.3.6). */
    @Override
    public boolean makesVulnerable() {
        return true;
    }

    @Override
    public boolean canUse(BossEnemy boss, GameWorld w) {
        return true;
    }

    /**
     * Garis lurus yang melewati 'through' ke dua arah, termasuk 'through'.
     * Tiap arah berhenti sebelum Block / Gate tertutup / batas map (F05.3.1 poin 8).
     * Kosong kalau 'through' sendiri menghalangi.
     */
    protected Set<Position> line(Position through, boolean horizontal, GameWorld w) {
        GameMap map = w.getCurrentMap();
        Set<Position> result = new LinkedHashSet<>();
        if (map.blocksExplosion(through)) {
            return result;
        }
        result.add(through);
        Direction forward = horizontal ? Direction.RIGHT : Direction.DOWN;
        for (Direction d : new Direction[] { forward, forward.opposite() }) {
            for (Position p = through.translate(d); !map.blocksExplosion(p); p = p.translate(d)) {
                result.add(p);
            }
        }
        return result;
    }
}
