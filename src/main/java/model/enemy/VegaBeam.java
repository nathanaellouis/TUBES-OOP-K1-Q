package model.enemy;

import core.GameWorld;
import java.util.Set;
import model.common.Position;

/** Altair fase 1: satu baris/kolom yang melewati player, 1 detik. */
public class VegaBeam extends AbstractAttackPattern {

    public VegaBeam() {
        super("Vega Beam", 1.0);
    }

    @Override
    public Set<Position> computeTargets(BossEnemy boss, GameWorld w, Position target) {
        return line(target, boss.getDirection().isHorizontal(), w);
    }
}
