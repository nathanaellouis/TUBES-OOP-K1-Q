package model.enemy;

import core.GameWorld;
import java.util.Set;
import model.common.Position;

/** Altair: tanda tambah (+) berpusat di player, tiap lengan berhenti di Block, 1,5 detik. */
public class XBeam extends AbstractAttackPattern {

    public XBeam() {
        super("X-Beam", 1.5);
    }

    @Override
    public Set<Position> computeTargets(BossEnemy boss, GameWorld w, Position target) {
        Set<Position> result = line(target, true, w);
        result.addAll(line(target, false, w));
        return result;
    }
}
