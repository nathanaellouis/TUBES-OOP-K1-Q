package model.enemy;

import core.GameWorld;
import java.util.Set;
import model.common.Direction;
import model.common.Position;

/**
 * Cerberus: satu baris/kolom yang melewati player (fase 2: ditambah baris/kolom sebelahnya).
 * Baris atau kolom mengikuti arah hadap boss ke player.
 */
public class LaserSweep extends AbstractAttackPattern {

    public LaserSweep() {
        super("Laser Sweep", 1.0);
    }

    @Override
    public Set<Position> computeTargets(BossEnemy boss, GameWorld w, Position target) {
        boolean horizontal = boss.getDirection().isHorizontal();
        Set<Position> result = line(target, horizontal, w);
        if (boss.getCurrentPhase() >= 2) {
            Direction side = horizontal ? Direction.DOWN : Direction.RIGHT;
            Position adjacent = target.translate(side);
            if (w.getCurrentMap().blocksExplosion(adjacent)) {
                adjacent = target.translate(side.opposite());
            }
            result.addAll(line(adjacent, horizontal, w));
        }
        return result;
    }
}
