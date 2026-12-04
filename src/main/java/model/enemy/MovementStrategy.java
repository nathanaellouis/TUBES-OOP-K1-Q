package model.enemy;

import core.GameWorld;
import java.util.Optional;
import model.common.Direction;

/** Strategy pattern: cara Normal Enemy memilih arah, bisa ditukar saat runtime lewat setMovement(). */
public interface MovementStrategy {

    /** Arah langkah berikutnya, atau kosong kalau enemy diam pada tick ini. */
    Optional<Direction> nextDirection(NormalEnemy self, GameWorld w);
}
