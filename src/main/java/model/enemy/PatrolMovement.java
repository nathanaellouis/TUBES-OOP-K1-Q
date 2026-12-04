package model.enemy;

import core.GameWorld;
import java.util.Optional;
import model.common.Direction;

/** F05.2.1: bolak-balik mengikuti jalur patrol. Kalau sedang di luar jalur, berjalan kembali ke titik jalur. */
public class PatrolMovement implements MovementStrategy {

    @Override
    public Optional<Direction> nextDirection(NormalEnemy self, GameWorld w) {
        if (self.getPosition().equals(self.getRoutePoint())) {
            self.nextRoutePoint();
        }
        return PathFinder.nextStep(self.getPosition(), self.getRoutePoint(), w);
    }
}
