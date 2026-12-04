package model.enemy;

import core.GameWorld;
import java.util.List;
import java.util.Optional;
import model.bomb.Explosion;
import model.common.Direction;
import model.common.Position;
import model.map.GameMap;

/** F05.2: 1 health, skor 100. Gerakannya diserahkan ke MovementStrategy (patrol atau chase). */
public class NormalEnemy extends Enemy {

    public static final int SCORE = 100;
    /** Kecepatan jalan antar-petak (petak per detik); tiap petak lalu berhenti STEP_PAUSE detik. */
    public static final double SPEED = 1.25;

    private volatile MovementStrategy movement;
    private final List<Position> patrolRoute;
    private int routeIndex;

    public NormalEnemy(Position spawn, List<Position> patrolRoute, MovementStrategy movement) {
        super(spawn, 1, SPEED, SCORE);
        if (patrolRoute == null || patrolRoute.isEmpty()) {
            throw new IllegalArgumentException("Jalur patrol tidak boleh kosong");
        }
        this.patrolRoute = List.copyOf(patrolRoute);
        this.movement = movement;
    }

    /**
     * Jalur patrol bawaan: garis lurus walkable terpanjang (horizontal atau vertikal)
     * yang melewati spawn. Enemy bolak-balik di antara kedua ujungnya.
     */
    public static List<Position> straightRoute(Position spawn, GameMap map) {
        List<Position> best = List.of(spawn);
        int bestLength = 0;
        for (Direction axis : List.of(Direction.LEFT, Direction.UP)) {
            Position a = farthestWalkable(spawn, axis, map);
            Position b = farthestWalkable(spawn, axis.opposite(), map);
            int length = a.manhattanDistance(b);
            if (length > bestLength) {
                bestLength = length;
                best = List.of(a, b);
            }
        }
        return best;
    }

    private static Position farthestWalkable(Position from, Direction d, GameMap map) {
        Position p = from;
        while (map.isWalkable(p.translate(d))) {
            p = p.translate(d);
        }
        return p;
    }

    @Override
    public void update(double dt, GameWorld w) {
        if (!isAlive()) {
            return;
        }
        moveCooldown -= dt;
        if (moveCooldown <= 0) {
            moveCooldown = stepInterval();
            // Terhalang (enemy lain/bomb): putar balik supaya dua enemy di satu lorong tidak saling tunggu.
            Optional<Direction> d = movement.nextDirection(this, w);
            if (d.isPresent() && !tryStep(d.get(), w)) {
                nextRoutePoint();
            }
        }
        checkContact(w);
    }

    @Override
    public void onExplosionHit(Explosion e) {
        takeDamage(1);
    }

    public void setMovement(MovementStrategy movement) {
        this.movement = movement;
    }

    public MovementStrategy getMovement() {
        return movement;
    }

    public List<Position> getPatrolRoute() {
        return patrolRoute;
    }

    public Position getRoutePoint() {
        return patrolRoute.get(routeIndex);
    }

    /** Pindah ke titik jalur berikutnya (memutar) dan kembalikan titik itu. */
    public Position nextRoutePoint() {
        routeIndex = (routeIndex + 1) % patrolRoute.size();
        return getRoutePoint();
    }

    @Override
    public String getSpriteKey() {
        return "enemy_normal";
    }
}
