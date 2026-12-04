package model.enemy;

import core.GameWorld;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import model.common.Position;
import model.map.GameMap;

/** Cerberus: 3 misil (fase 2: 5) ke petak kosong berbeda, salah satunya posisi player saat Warning. */
public class MissileBarrage extends AbstractAttackPattern {

    /** Misil acak jatuh dalam radius ini dari player agar tetap relevan. */
    public static final int SCATTER_RADIUS = 3;

    public MissileBarrage() {
        super("Missile Barrage", 1.0);
    }

    public static int missileCount(int phase) {
        return phase >= 2 ? 5 : 3;
    }

    @Override
    public Set<Position> computeTargets(BossEnemy boss, GameWorld w, Position target) {
        GameMap map = w.getCurrentMap();
        List<Position> candidates = new ArrayList<>();
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                Position p = new Position(x, y);
                if (!p.equals(target) && map.isWalkable(p) && p.manhattanDistance(target) <= SCATTER_RADIUS) {
                    candidates.add(p);
                }
            }
        }
        Collections.shuffle(candidates, boss.getRng());
        Set<Position> result = new LinkedHashSet<>();
        result.add(target);
        int count = missileCount(boss.getCurrentPhase());
        for (Position p : candidates) {
            if (result.size() >= count) {
                break;
            }
            result.add(p);
        }
        return result;
    }
}
