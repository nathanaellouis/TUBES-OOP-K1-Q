package model.enemy;

import java.util.HashSet;
import java.util.Set;
import model.common.Damageable;
import model.common.Position;
import model.player.Player;

/**
 * Satu serangan boss yang sedang berjalan: Warning lalu aktif.
 * Target dibekukan saat dibuat (F05.3.1 poin 5). Field yang dibaca GUI dibuat volatile.
 */
public class BossAttack {

    private final AttackPattern pattern;
    private final Set<Position> targets;
    private volatile double warningLeft;
    private volatile double activeLeft;
    private final Set<Damageable> hitTargets = new HashSet<>();

    public BossAttack(AttackPattern pattern, Set<Position> targets, double warningTime, double duration) {
        this.pattern = pattern;
        this.targets = Set.copyOf(targets);
        this.warningLeft = warningTime;
        this.activeLeft = duration;
    }

    public void update(double dt) {
        if (warningLeft > 0) {
            warningLeft -= dt;
        } else {
            activeLeft -= dt;
        }
    }

    public boolean isWarning() {
        return warningLeft > 0;
    }

    public boolean isActive() {
        return warningLeft <= 0 && activeLeft > 0;
    }

    public boolean isFinished() {
        return warningLeft <= 0 && activeLeft <= 0;
    }

    /** Satu aktivasi hanya melukai tiap player sekali (F01.2.2 poin 2). */
    public void tryHit(Player p) {
        if (isActive() && targets.contains(p.getPosition()) && !hitTargets.contains(p) && p.takeDamage(1)) {
            hitTargets.add(p);
        }
    }

    public AttackPattern getPattern() {
        return pattern;
    }

    public Set<Position> getTargets() {
        return targets;
    }
}
