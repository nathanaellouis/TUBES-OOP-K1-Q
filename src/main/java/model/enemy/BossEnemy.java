package model.enemy;

import core.GameWorld;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import model.bomb.Explosion;
import model.common.Direction;
import model.common.Position;
import model.player.Player;

/**
 * Aturan umum boss (F05.3.1). Siklus: IDLE -> WARNING (1 s) -> ATTACKING (durasi pola)
 * -> COOLDOWN (5 s, rentan 4 s pertama kalau polanya membuat rentan) -> IDLE.
 * Subclass cukup menentukan pola per fase lewat getAvailablePatterns().
 */
public abstract class BossEnemy extends Enemy {

    public static final double WARNING_TIME = 1.0;
    public static final double COOLDOWN = 5.0;
    public static final double VULN_WINDOW = 4.0;
    /** Boss hanya menyerang player dalam jarak ini (jangkauan, poin 2). */
    public static final int ENGAGE_RANGE = 6;
    /** Batas area pertarungan dari titik spawn boss (poin 6). */
    public static final int ARENA_RADIUS = 3;
    private static final double MOVE_SPEED = 0.8;

    protected final int maxHealth;
    protected volatile int currentPhase = 1;
    protected volatile Direction direction = Direction.DOWN;
    protected AttackPattern attackPattern;
    protected AttackPattern lastPattern;
    protected double attackCooldown;
    protected volatile boolean vulnerable;
    protected double vulnerableTimer;
    protected volatile BossState state = BossState.IDLE;
    protected volatile BossAttack currentAttack;
    protected Player targetPlayer;
    protected final Random rng;

    protected BossEnemy(Position spawn, int maxHealth, int scoreValue, Random rng) {
        super(spawn, maxHealth, MOVE_SPEED, scoreValue);
        this.maxHealth = maxHealth;
        this.rng = rng;
    }

    /** Pola yang tersedia pada fase sekarang. Harus mengembalikan instance yang sama tiap panggilan. */
    protected abstract List<AttackPattern> getAvailablePatterns();

    @Override
    public void update(double dt, GameWorld w) {
        if (!isAlive()) {
            return;
        }
        switch (state) {
            case IDLE -> startAttack(w);
            case WARNING, ATTACKING -> runAttack(dt, w);
            case COOLDOWN -> cooldown(dt, w);
        }
        checkContact(w);
    }

    protected void startAttack(GameWorld w) {
        targetPlayer = pickTarget(w);
        if (targetPlayer == null) {
            return;
        }
        attackPattern = selectNextPattern(w);
        if (attackPattern == null) {
            return;
        }
        Position target = targetPlayer.getPosition();
        direction = faceToward(target);
        currentAttack = new BossAttack(attackPattern, attackPattern.computeTargets(this, w, target),
                WARNING_TIME, attackPattern.getDuration(currentPhase));
        state = BossState.WARNING;
    }

    private void runAttack(double dt, GameWorld w) {
        BossAttack attack = currentAttack;
        attack.update(dt);
        if (attack.isActive()) {
            state = BossState.ATTACKING;
            for (Player p : w.getAlivePlayers()) {
                attack.tryHit(p);
            }
        } else if (attack.isFinished()) {
            finishAttack();
        }
    }

    protected void finishAttack() {
        lastPattern = attackPattern;
        vulnerable = attackPattern.makesVulnerable();
        vulnerableTimer = vulnerable ? VULN_WINDOW : 0;
        attackCooldown = COOLDOWN;
        currentAttack = null;
        state = BossState.COOLDOWN;
    }

    private void cooldown(double dt, GameWorld w) {
        attackCooldown -= dt;
        if (vulnerable) {
            vulnerableTimer -= dt;
            vulnerable = vulnerableTimer > 0;
        }
        approachTarget(dt, w);
        if (attackCooldown <= 0) {
            state = BossState.IDLE;
        }
    }

    /** Selama cooldown boss mendekati target, tanpa keluar arena (kontak = damage). */
    private void approachTarget(double dt, GameWorld w) {
        moveCooldown -= dt;
        if (moveCooldown > 0 || targetPlayer == null || !targetPlayer.isAlive()) {
            return;
        }
        moveCooldown = stepInterval();
        PathFinder.nextStep(getPosition(), targetPlayer.getPosition(), w, this::inArena)
                .ifPresent(d -> {
                    direction = d;
                    tryStep(d, w);
                });
    }

    private boolean inArena(Position p) {
        return p.manhattanDistance(getSpawnPosition()) <= ARENA_RADIUS;
    }

    /** Acak dari pola yang bisa dipakai, tanpa mengulang pola terakhir kalau ada pilihan lain (poin 2-3). */
    protected AttackPattern selectNextPattern(GameWorld w) {
        List<AttackPattern> usable = new ArrayList<>();
        for (AttackPattern p : getAvailablePatterns()) {
            if (p.canUse(this, w)) {
                usable.add(p);
            }
        }
        if (usable.isEmpty()) {
            return null;
        }
        List<AttackPattern> fresh = new ArrayList<>(usable);
        fresh.remove(lastPattern);
        List<AttackPattern> pool = fresh.isEmpty() ? usable : fresh;
        return pool.get(rng.nextInt(pool.size()));
    }

    /** [B04] Player hidup terdekat dalam jangkauan, atau null. */
    protected Player pickTarget(GameWorld w) {
        return w.nearestPlayer(getPosition())
                .filter(p -> p.getPosition().manhattanDistance(getPosition()) <= ENGAGE_RANGE)
                .orElse(null);
    }

    private Direction faceToward(Position target) {
        int dx = target.x() - getPosition().x();
        int dy = target.y() - getPosition().y();
        if (dx == 0 && dy == 0) {
            return direction;
        }
        if (Math.abs(dx) >= Math.abs(dy)) {
            return dx > 0 ? Direction.RIGHT : Direction.LEFT;
        }
        return dy > 0 ? Direction.DOWN : Direction.UP;
    }

    /** Boss hanya menerima damage saat rentan (F03.2 poin 5). Normal/Remote 1, Pumped 2. */
    @Override
    public void onExplosionHit(Explosion e) {
        takeDamage(e.getBossDamage());
    }

    @Override
    public boolean takeDamage(int amount) {
        if (!vulnerable || !super.takeDamage(amount)) {
            return false;
        }
        checkPhase();
        return true;
    }

    protected void checkPhase() {
        if (currentPhase == 1 && health <= getPhaseTwoThreshold()) {
            currentPhase = 2;
        }
    }

    /** Fase 2 saat health mencapai setengah maksimum (poin 3). */
    protected int getPhaseTwoThreshold() {
        return maxHealth / 2;
    }

    public BossAttack getCurrentAttack() {
        return currentAttack;
    }

    public boolean isVulnerable() {
        return vulnerable;
    }

    public BossState getState() {
        return state;
    }

    public int getCurrentPhase() {
        return currentPhase;
    }

    public Direction getDirection() {
        return direction;
    }

    public int getMaxHealth() {
        return maxHealth;
    }

    public Random getRng() {
        return rng;
    }

    @Override
    public char getSymbol() {
        return 'B';
    }
}
