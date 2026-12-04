package model.player;

import core.GameWorld;
import exception.InvalidActionException;
import java.util.List;
import java.util.Optional;
import model.bomb.Bomb;
import model.bomb.BombFactory;
import model.bomb.Explosion;
import model.bomb.RemoteBomb;
import model.common.Damageable;
import model.common.Direction;
import model.common.Entity;
import model.common.Position;
import model.common.Updatable;
import model.powerup.PowerUp;

public class Player extends Entity implements Damageable, Updatable {
    public static final int MAX_LIVES = 5;
    public static final int MAX_CAPACITY = 3;
    public static final int MAX_RANGE = 5;
    public static final double MAX_SPEED_BONUS = 1.0;
    public static final double BASE_SPEED = 3.0;
    private static final double INVULNERABLE_DURATION = 1.5;

    private int playerId;
    private Position spawnPosition;
    private Direction direction;
    private int lives;
    private int bombCapacity;
    private int activeBombs;
    private int blastRange;
    private double baseSpeed;
    private double speed;
    private double moveCooldown;
    private boolean invulnerable;
    private double invulnerableTimer;
    private boolean remoteUnlocked;
    private BombType selectedBomb;
    private boolean needsRespawn;

    public Player(int playerId) {
        this(playerId, new Position(1, 1));
    }

    public Player(int playerId, Position spawnPosition) {
        super(spawnPosition);
        this.playerId = playerId;
        this.spawnPosition = spawnPosition;
        this.direction = Direction.DOWN;
        this.lives = 3;
        this.bombCapacity = 1;
        this.activeBombs = 0;
        this.blastRange = 1;
        this.baseSpeed = BASE_SPEED;
        this.speed = this.baseSpeed;
        this.moveCooldown = 0.0;
        this.invulnerable = false;
        this.invulnerableTimer = 0.0;
        this.remoteUnlocked = false;
        this.selectedBomb = BombType.NORMAL;
        this.needsRespawn = false;
    }

    public boolean move(Direction d, GameWorld w) {
        if (!isAlive() || d == null || moveCooldown > 0 || w == null) {
            return false;
        }

        this.direction = d;
        Position target = getPosition().translate(d);

        Optional<Bomb> bombAhead = w.getBombs().firstAt(target);
        if (bombAhead.isPresent() && bombAhead.get().isActive()) {
            Bomb b = bombAhead.get();
            if (!b.isPassableFor(this)) {
                tryKick(d, w);
                return false;
            }
        }

        if (w.isBlocked(target) || w.getEnemies().anyAt(target)) {
            return false;
        }

        Position oldPos = getPosition();
        setPosition(target);
        this.moveCooldown = 1.0 / this.speed;

        Optional<Bomb> bombUnderOld = w.getBombs().firstAt(oldPos);
        if (bombUnderOld.isPresent()) {
            bombUnderOld.get().onPlayerLeft(this);
        }

        if (w.getCurrentMap() != null) {
            w.getCurrentMap().onPlayerEnter(target);
        }

        Optional<PowerUp> powerUp = w.getPowerUps().firstAt(target);
        if (powerUp.isPresent() && powerUp.get().isActive()) {
            collect(powerUp.get());
        }

        return true;
    }

    public Bomb placeBomb(GameWorld w) throws InvalidActionException {
        if (!isAlive()) {
            throw new InvalidActionException("Player sudah tidak aktif.");
        }
        if (activeBombs >= bombCapacity) {
            throw new InvalidActionException("Kapasitas bomb sudah penuh.");
        }
        if (selectedBomb == BombType.REMOTE && !remoteUnlocked) {
            throw new InvalidActionException("Remote Detonator belum diperoleh.");
        }
        if (w.getCurrentMap() != null && !w.getCurrentMap().canPlaceBomb(getPosition())) {
            throw new InvalidActionException("Petak ini tidak bisa dipasangi bomb.");
        }
        if (w.getBombs().firstAt(getPosition()).isPresent()) {
            throw new InvalidActionException("Petak ini sudah ditempati bomb.");
        }

        Bomb bomb = BombFactory.create(selectedBomb, this, getPosition());

        for (Player p : w.getAlivePlayers()) {
            if (p.getPosition().equals(getPosition())) {
                bomb.allowPass(p);
            }
        }

        activeBombs++;
        w.addBomb(bomb);
        return bomb;
    }

    public void selectBomb(BombType t) throws InvalidActionException {
        if (t == null) {
            throw new InvalidActionException("Jenis bomb tidak boleh null.");
        }
        if (t == BombType.REMOTE && !remoteUnlocked) {
            throw new InvalidActionException("Remote Bomb belum terbuka.");
        }
        this.selectedBomb = t;
    }

    public void detonateRemote(GameWorld w) {
        if (!isAlive() || !remoteUnlocked || w == null) {
            return;
        }
        List<Bomb> allBombs = w.getBombs().getAll();
        for (Bomb b : allBombs) {
            if (b instanceof RemoteBomb && b.getOwner() == this && b.isActive() && !b.isExploded()) {
                Explosion exp = b.trigger(w);
                if (exp != null) {
                    w.addExplosion(exp);
                }
            }
        }
    }

    public boolean tryKick(Direction d, GameWorld w) {
        Position bombPos = getPosition().translate(d);
        Optional<Bomb> bombOpt = w.getBombs().firstAt(bombPos);
        if (!bombOpt.isPresent()) {
            return false;
        }

        Bomb bomb = bombOpt.get();
        Position nextAfterBomb = bombPos.translate(d);

        if (w.isBlocked(nextAfterBomb) || w.isOccupied(nextAfterBomb)) {
            return false;
        }
        return bomb.kick(d);
    }

    @Override
    public boolean takeDamage(int amount) {
        if (!isAlive() || invulnerable || amount <= 0) {
            return false;
        }

        lives -= amount;
        if (lives <= 0) {
            lives = 0;
            deactivate();
        } else {
            invulnerable = true;
            invulnerableTimer = INVULNERABLE_DURATION;
            needsRespawn = true;
        }
        return true;
    }

    public void resetToSpawn() {
        setPosition(this.spawnPosition);
    }

    public void respawn(GameWorld w) {
        if (!isAlive()) {
            return;
        }

        Position target = this.spawnPosition;
        if (w != null && w.getCurrentMap() != null
                && (w.isBlocked(target) || isOccupiedByOther(target, w))) {
            Optional<Position> freeTile = w.getCurrentMap().findNearestWalkable(
                    this.spawnPosition,
                    pos -> !w.isBlocked(pos) && !isOccupiedByOther(pos, w)
            );
            if (freeTile.isPresent()) {
                target = freeTile.get();
            }
        }

        setPosition(target);
        this.invulnerable = true;
        this.invulnerableTimer = INVULNERABLE_DURATION;
        this.needsRespawn = false;
    }

    private boolean isOccupiedByOther(Position pos, GameWorld w) {
        for (Player other : w.getAlivePlayers()) {
            if (other != this && other.getPosition().equals(pos)) {
                return true;
            }
        }
        return w.getEnemies().anyAt(pos) || w.getBombs().anyAt(pos);
    }

    public void onBombFinished() {
        if (activeBombs > 0) {
            activeBombs--;
        }
    }

    public void collect(PowerUp p) {
        if (p != null && p.isActive()) {
            p.applyTo(this);
            p.deactivate();
        }
    }

    public void increaseCapacity() {
        if (bombCapacity < MAX_CAPACITY) {
            bombCapacity++;
        }
    }

    public void increaseRange() {
        if (blastRange < MAX_RANGE) {
            blastRange++;
        }
    }

    public void increaseSpeed() {
        double maxSpeed = baseSpeed * (1.0 + MAX_SPEED_BONUS);
        speed = speed + (baseSpeed * 0.5);
        if (speed > maxSpeed) {
            speed = maxSpeed;
        }
    }

    public void addLife() {
        if (lives < MAX_LIVES) {
            lives++;
        }
    }

    public void unlockRemote() {
        this.remoteUnlocked = true;
    }

    @Override
    public void update(double dt) {
        if (invulnerable) {
            invulnerableTimer -= dt;
            if (invulnerableTimer <= 0) {
                invulnerable = false;
                invulnerableTimer = 0;
            }
        }
        if (moveCooldown > 0) {
            moveCooldown -= dt;
            if (moveCooldown < 0) {
                moveCooldown = 0;
            }
        }
    }

    @Override
    public boolean isAlive() {
        return isActive() && lives > 0;
    }

    @Override
    public String getSpriteKey() {
        if (playerId == 2) {
            return "player_2";
        }
        return "player_1";
    }

    @Override
    public char getSymbol() {
        return 'P';
    }

    public int getPlayerId() {
        return playerId;
    }

    public Position getSpawnPosition() {
        return spawnPosition;
    }

    public Direction getDirection() {
        return direction;
    }

    public int getLives() {
        return lives;
    }

    /** Nyawa awal selain 3 (dipakai Testing Mode). Dipanggil sebelum permainan berjalan. */
    public void setStartingLives(int lives) {
        if (lives <= 0) {
            throw new IllegalArgumentException("Nyawa awal harus positif");
        }
        this.lives = lives;
    }

    public int getBombCapacity() {
        return bombCapacity;
    }

    public int getActiveBombs() {
        return activeBombs;
    }

    public int getBlastRange() {
        return blastRange;
    }

    public double getSpeed() {
        return speed;
    }

    public boolean isInvulnerable() {
        return invulnerable;
    }

    public boolean isRemoteUnlocked() {
        return remoteUnlocked;
    }

    public BombType getSelectedBomb() {
        return selectedBomb;
    }

    public boolean isNeedsRespawn() {
        return needsRespawn;
    }
}