package model.enemy;

import core.GameWorld;
import model.bomb.Explosion;
import model.common.Damageable;
import model.common.Direction;
import model.common.Entity;
import model.common.Position;
import model.player.Player;

/**
 * Kelas dasar Normal Enemy dan Boss (F05.1). Perilaku tiap tick dan reaksi
 * terhadap Explosion berbeda per subclass (polymorphism).
 *
 * Semua method yang mengubah state dipanggil di bawah world.writeLock() oleh
 * EnemyLoop atau BombMapLoop, jadi field biasa sudah cukup.
 */
public abstract class Enemy extends Entity implements Damageable {

    protected int health;
    protected double speed; // petak per detik
    protected final int scoreValue;
    protected double moveCooldown;
    private final Position spawnPosition;

    /** Jeda diam (detik) di setiap petak sebelum enemy melangkah lagi, supaya geraknya tidak beruntun. */
    public static final double STEP_PAUSE = 0.35;

    protected Enemy(Position spawn, int health, double speed, int scoreValue) {
        super(spawn);
        this.spawnPosition = spawn;
        this.health = health;
        this.speed = speed;
        this.scoreValue = scoreValue;
    }

    /** Waktu antar-langkah: berjalan satu petak (1 / speed) lalu berhenti sebentar (STEP_PAUSE). */
    protected double stepInterval() {
        return 1.0 / speed + STEP_PAUSE;
    }

    /** Satu tick EnemyLoop: gerak, serang, dan cek kontak. */
    public abstract void update(double dt, GameWorld w);

    /** Dipanggil Explosion.applyEffects sekali per ledakan. */
    public abstract void onExplosionHit(Explosion e);

    @Override
    public boolean takeDamage(int amount) {
        if (!isAlive() || amount <= 0) {
            return false;
        }
        health = Math.max(0, health - amount);
        if (health == 0) {
            deactivate();
        }
        return true;
    }

    @Override
    public boolean isAlive() {
        return isActive() && health > 0;
    }

    /** Kontak dengan enemy mengurangi 1 nyawa player di petak yang sama (F01.2.2). */
    public void checkContact(GameWorld w) {
        for (Player p : w.getAlivePlayers()) {
            if (p.getPosition().equals(getPosition())) {
                p.takeDamage(1);
            }
        }
    }

    /** Melangkah satu petak; gagal kalau terhalang tile, bomb, atau enemy lain. Player boleh ditabrak (kontak). */
    protected boolean tryStep(Direction d, GameWorld w) {
        Position next = getPosition().translate(d);
        if (w.isBlocked(next) || w.getBombs().anyAt(next) || w.getEnemies().anyAt(next)) {
            return false;
        }
        setPosition(next);
        return true;
    }

    public int getHealth() {
        return health;
    }

    public double getSpeed() {
        return speed;
    }

    public int getScoreValue() {
        return scoreValue;
    }

    public Position getSpawnPosition() {
        return spawnPosition;
    }

    @Override
    public char getSymbol() {
        return 'E';
    }
}
