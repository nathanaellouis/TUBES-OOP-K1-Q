package model.enemy;

import core.GameWorld;
import java.util.Optional;
import model.common.Direction;
import model.player.Player;

/**
 * F05.2.2-5: PATROL selama tidak ada player dalam 3 petak, CHASE kalau ada.
 * Saat kembali PATROL, PatrolMovement membawa enemy pulang ke jalurnya.
 */
public class ChaseMovement implements MovementStrategy {

    public static final int DETECTION_RANGE = 3;

    private final PatrolMovement patrol = new PatrolMovement();
    private volatile EnemyMode mode = EnemyMode.PATROL;

    @Override
    public Optional<Direction> nextDirection(NormalEnemy self, GameWorld w) {
        Optional<Player> target = chooseTarget(self, w);
        mode = target.isPresent() ? EnemyMode.CHASE : EnemyMode.PATROL;
        if (target.isPresent()) {
            return PathFinder.nextStep(self.getPosition(), target.get().getPosition(), w);
        }
        return patrol.nextDirection(self, w);
    }

    /** [B04] Player hidup terdekat yang masuk jarak deteksi. */
    private Optional<Player> chooseTarget(NormalEnemy self, GameWorld w) {
        return w.nearestPlayer(self.getPosition())
                .filter(p -> p.getPosition().manhattanDistance(self.getPosition()) <= DETECTION_RANGE);
    }

    public EnemyMode getMode() {
        return mode;
    }
}
