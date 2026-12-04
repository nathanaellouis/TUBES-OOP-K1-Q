package core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import model.bomb.Bomb;
import model.bomb.Explosion;
import model.common.Damageable;
import model.common.EntityRegistry;
import model.common.OccupancyView;
import model.common.Position;
import model.enemy.BossEncounter;
import model.enemy.Enemy;
import model.map.GameMap;
import model.player.Player;
import model.powerup.PowerUp;

/** Wadah seluruh isi dunia permainan (F00.1). Dibuat oleh WorldFactory. */
public class GameWorld implements OccupancyView {
    private GameMap currentMap;
    private final List<Player> players = new CopyOnWriteArrayList<>();
    private final EntityRegistry<Enemy> enemies = new EntityRegistry<>();
    private final EntityRegistry<Bomb> bombs = new EntityRegistry<>();
    private final EntityRegistry<Explosion> explosions = new EntityRegistry<>();
    private final EntityRegistry<PowerUp> powerUps = new EntityRegistry<>();
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private volatile BossEncounter bossEncounter;

    public GameMap getCurrentMap() {
        return currentMap;
    }

    public void setCurrentMap(GameMap currentMap) {
        this.currentMap = currentMap;
        if (currentMap != null) {
            currentMap.bindOccupancy(this);
        }
    }

    public void addPlayer(Player p) {
        players.add(p);
    }

    public List<Player> getPlayers() {
        return List.copyOf(players);
    }

    public List<Player> getAlivePlayers() {
        List<Player> alive = new ArrayList<>();
        for (Player p : players) {
            if (p.isAlive()) {
                alive.add(p);
            }
        }
        return alive;
    }

    /** [B04] Player hidup terdekat dari posisi p (dipakai Enemy dan Boss untuk memilih target). */
    public Optional<Player> nearestPlayer(Position p) {
        return getAlivePlayers().stream()
                .min(Comparator.comparingInt(pl -> pl.getPosition().manhattanDistance(p)));
    }

    /** Semua Normal Enemy dan seluruh boss (Cerberus lalu Altair) sudah kalah. */
    public boolean allEnemiesDefeated() {
        return enemies.getActive().isEmpty() && (bossEncounter == null || bossEncounter.isCleared());
    }

    public BossEncounter getBossEncounter() {
        return bossEncounter;
    }

    public void setBossEncounter(BossEncounter bossEncounter) {
        this.bossEncounter = bossEncounter;
    }

    public boolean allPlayersDead() {
        return !players.isEmpty() && getAlivePlayers().isEmpty();
    }

    public EntityRegistry<Enemy> getEnemies() {
        return enemies;
    }

    public EntityRegistry<Bomb> getBombs() {
        return bombs;
    }

    public EntityRegistry<Explosion> getExplosions() {
        return explosions;
    }

    public EntityRegistry<PowerUp> getPowerUps() {
        return powerUps;
    }

    public void addBomb(Bomb b) {
        bombs.add(b);
    }

    public void addExplosion(Explosion e) {
        explosions.add(e);
    }

    public void addPowerUp(PowerUp p) {
        powerUps.add(p);
    }

    public boolean isBlocked(Position p) {
        if (currentMap == null) {
            return false;
        }
        return !currentMap.isWalkable(p);
    }

    @Override
    public boolean isOccupied(Position p) {
        for (Player player : players) {
            if (player.isAlive() && player.getPosition().equals(p)) {
                return true;
            }
        }
        return enemies.anyAt(p) || bombs.anyAt(p);
    }

    @Override
    public List<? extends Damageable> playersAt(Position p) {
        List<Player> result = new ArrayList<>();
        for (Player player : players) {
            if (player.isAlive() && player.getPosition().equals(p)) {
                result.add(player);
            }
        }
        return result;
    }

    public Lock writeLock() {
        return lock.writeLock();
    }

    public Lock readLock() {
        return lock.readLock();
    }
}