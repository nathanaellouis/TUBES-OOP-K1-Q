package model.enemy;

import core.GameWorld;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import model.common.Direction;
import model.common.Position;

/** BFS di atas petak walkable yang tidak berisi bomb. Enemy lain diabaikan (mereka bergerak). */
public final class PathFinder {

    private PathFinder() {
    }

    /** Arah langkah pertama dari 'from' menuju 'to'; kosong kalau sudah sampai atau tidak ada jalur. */
    public static Optional<Direction> nextStep(Position from, Position to, GameWorld w) {
        return nextStep(from, to, w, p -> true);
    }

    /** Sama, tetapi hanya melewati petak yang lolos 'allowed' (misalnya batas arena boss). */
    public static Optional<Direction> nextStep(Position from, Position to, GameWorld w, Predicate<Position> allowed) {
        if (from.equals(to)) {
            return Optional.empty();
        }
        Map<Position, Direction> firstStep = new HashMap<>();
        Deque<Position> queue = new ArrayDeque<>();
        firstStep.put(from, null);
        queue.add(from);
        while (!queue.isEmpty()) {
            Position cur = queue.poll();
            for (Direction d : Direction.values()) {
                Position next = cur.translate(d);
                if (firstStep.containsKey(next) || w.isBlocked(next) || w.getBombs().anyAt(next) || !allowed.test(next)) {
                    continue;
                }
                Direction first = cur.equals(from) ? d : firstStep.get(cur);
                if (next.equals(to)) {
                    return Optional.of(first);
                }
                firstStep.put(next, first);
                queue.add(next);
            }
        }
        return Optional.empty();
    }
}
