package view;

import core.GameEngine;
import core.GameWorld;
import core.state.CharacterSelectState;
import core.state.GameState;
import core.state.GameStateType;
import core.state.MenuState;
import core.state.PausedState;
import model.bomb.Bomb;
import model.bomb.Explosion;
import model.common.Position;
import model.enemy.BossAttack;
import model.enemy.BossEnemy;
import model.enemy.Enemy;
import model.enemy.LaserSweep;
import model.enemy.MissileBarrage;
import model.map.Gate;
import model.map.GateState;
import model.map.GameMap;
import model.map.LaserState;
import model.map.LaserTrap;
import model.player.BombType;
import model.player.Player;
import model.powerup.PowerUp;

import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * [Bonus kreativitas] Penentu lagu dan efek suara.
 *
 * Dipanggil tiap frame oleh GameWindow (thread GUI). Kelas ini hanya MEMBACA keadaan engine dan
 * dunia permainan lalu membandingkannya dengan frame sebelumnya (bomb baru, musuh hilang, nyawa
 * berkurang, dst.), jadi logika game di package core/model tidak perlu tahu soal suara (MVC).
 */
public class SoundDirector {
    private final GameEngine engine;
    private final SoundManager sound;

    // ---- layar & menu
    private GameStateType lastType;
    private GameState lastState;
    private GameWorld lastWorld;
    private int lastIndex = -1;
    private boolean lastHowTo;
    private final int[] lastCursor = new int[2];
    private final boolean[] lastLocked = new boolean[2];
    private String lastMessage = "";

    // ---- dunia permainan (dibandingkan per frame)
    private Set<Bomb> bombs = identitySet();
    private Set<Explosion> explosions = identitySet();
    private Set<Enemy> enemies = identitySet();
    private Map<PowerUp, Position> powerUps = new IdentityHashMap<>();
    private final Map<BossEnemy, Integer> bossHealth = new IdentityHashMap<>();
    private final Map<BossEnemy, BossAttack> bossAttack = new IdentityHashMap<>();
    private final Map<BossAttack, Boolean> attackWarning = new IdentityHashMap<>();
    private final Map<Integer, Integer> lives = new HashMap<>();
    private final Map<Integer, BombType> selectedBomb = new HashMap<>();
    private final Map<Gate, GateState> gates = new IdentityHashMap<>();
    private LaserState laserState;
    private boolean exitOpen;
    private int lastSecond;
    private long lastExplosionSound;
    private long lastEnemySound;

    public SoundDirector(GameEngine engine, SoundManager sound) {
        this.engine = engine;
        this.sound = sound;
    }

    private static <T> Set<T> identitySet() {
        return Collections.newSetFromMap(new IdentityHashMap<>());
    }

    /** Dipanggil tiap frame. */
    public void tick() {
        GameState state = engine.getCurrentState();
        GameStateType type = state.getType();
        GameWorld world = engine.getWorld();

        if (type != lastType) {
            onScreenChange(lastType, type, world != lastWorld);
        }
        if (state != lastState) {
            remember(state);              // state baru: catat posisi awal tanpa bunyi
        } else {
            menuSounds(state);
        }
        String msg = engine.getLastMessage();
        if (!msg.isEmpty() && !msg.equals(lastMessage)) {
            sound.play("sfx_menu_error", 0.7f);
        }
        lastMessage = msg;

        if (world != lastWorld) {
            snapshot(world);              // permainan baru: catat isi dunia tanpa bunyi
            lastWorld = world;
        } else if (type == GameStateType.PLAYING) {
            worldSounds(world);
        }
        lastType = type;
        lastState = state;
    }

    // ------------------------------------------------------------------ lagu per layar

    private void onScreenChange(GameStateType from, GameStateType to, boolean newGame) {
        switch (to) {
            case MENU, CHARACTER_SELECT -> {
                // menu, how to play, dan pilih karakter memakai lagu yang sama (tidak diulang dari awal)
                sound.playMusic("music_menu", from == GameStateType.MENU || from == GameStateType.CHARACTER_SELECT);
                if (from == GameStateType.MENU) {
                    sound.play("sfx_menu_confirm");
                } else if (from != null) {
                    sound.play("sfx_menu_back");
                }
            }
            case PLAYING -> {
                boolean resume = from == GameStateType.PAUSED && !newGame;
                sound.playMusic("music_ingame", resume);
                sound.play(resume ? "sfx_menu_confirm" : "sfx_game_start");
            }
            case PAUSED -> {
                sound.playMusic("music_pause", false);
                sound.play("sfx_pause_open");
            }
            case WIN -> sound.playMusic("music_win", false);
            case LOSE -> sound.playMusic("music_lose", false);
        }
    }

    // ------------------------------------------------------------------ menu

    private void remember(GameState s) {
        if (s instanceof MenuState m) {
            lastIndex = m.getSelectedIndex();
            lastHowTo = m.isShowingHowToPlay();
        } else if (s instanceof PausedState p) {
            lastIndex = p.getSelectedIndex();
        } else if (s instanceof CharacterSelectState c) {
            for (int i = 0; i < 2; i++) {
                lastCursor[i] = c.getCursor(i);
                lastLocked[i] = c.isLocked(i);
            }
        }
    }

    private void menuSounds(GameState s) {
        if (s instanceof MenuState m) {
            if (m.getSelectedIndex() != lastIndex) {
                sound.play("sfx_menu_move");
            }
            if (m.isShowingHowToPlay() != lastHowTo) {
                sound.play(m.isShowingHowToPlay() ? "sfx_menu_confirm" : "sfx_menu_back");
            }
        } else if (s instanceof PausedState p) {
            if (p.getSelectedIndex() != lastIndex) {
                sound.play("sfx_menu_move");
            }
        } else if (s instanceof CharacterSelectState c) {
            for (int i = 0; i < c.playerCount(); i++) {
                if (c.getCursor(i) != lastCursor[i]) {
                    sound.play("sfx_char_move");
                }
                if (c.isLocked(i) != lastLocked[i]) {
                    sound.play(c.isLocked(i) ? "sfx_char_lock" : "sfx_char_unlock");
                }
            }
        }
        remember(s);
    }

    // ------------------------------------------------------------------ permainan

    private void snapshot(GameWorld w) {
        bombs = identitySet();
        bombs.addAll(w.getBombs().getActive());
        explosions = identitySet();
        explosions.addAll(w.getExplosions().getActive());
        enemies = identitySet();
        enemies.addAll(w.getEnemies().getActive());
        powerUps = new IdentityHashMap<>();
        w.getPowerUps().getActive().forEach(p -> powerUps.put(p, p.getPosition()));
        bossHealth.clear();
        bossAttack.clear();
        attackWarning.clear();
        lives.clear();
        selectedBomb.clear();
        for (Player p : w.getPlayers()) {
            lives.put(p.getPlayerId(), p.getLives());
            selectedBomb.put(p.getPlayerId(), p.getSelectedBomb());
        }
        gates.clear();
        GameMap map = w.getCurrentMap();
        if (map != null) {
            map.getGates().forEach(g -> gates.put(g, g.getState()));
        }
        laserState = currentLaser(w);
        exitOpen = w.allEnemiesDefeated();
        lastSecond = engine.getTimer().getRemaining();
    }

    private void worldSounds(GameWorld w) {
        long now = System.currentTimeMillis();

        // bomb dipasang
        List<Bomb> nowBombs = w.getBombs().getActive();
        for (Bomb b : nowBombs) {
            if (!bombs.contains(b)) {
                sound.play("sfx_bomb_place", 0.8f);
            }
        }
        bombs = identitySet();
        bombs.addAll(nowBombs);

        // ledakan (ledakan berantai dibatasi supaya tidak terlalu keras)
        List<Explosion> nowExp = w.getExplosions().getActive();
        for (Explosion e : nowExp) {
            if (!explosions.contains(e) && now - lastExplosionSound > 70) {
                sound.play("sfx_explosion");
                lastExplosionSound = now;
            }
        }
        explosions = identitySet();
        explosions.addAll(nowExp);

        // musuh dan boss
        Set<Enemy> nowEnemies = identitySet();
        nowEnemies.addAll(w.getEnemies().getActive());
        for (Enemy e : enemies) {
            if (!nowEnemies.contains(e)) {
                if (e instanceof BossEnemy) {
                    sound.play("sfx_boss_die");
                } else if (now - lastEnemySound > 60) {
                    sound.play("sfx_enemy_die");
                    lastEnemySound = now;
                }
            }
        }
        for (Enemy e : nowEnemies) {
            if (e instanceof BossEnemy boss) {
                if (!enemies.contains(e)) {
                    sound.play("sfx_boss_appear");       // boss berikutnya muncul
                }
                bossSounds(boss);
            }
        }
        enemies = nowEnemies;

        // power-up diambil: hilang dan ada player di petaknya
        Map<PowerUp, Position> nowPu = new IdentityHashMap<>();
        w.getPowerUps().getActive().forEach(p -> nowPu.put(p, p.getPosition()));
        for (Map.Entry<PowerUp, Position> e : powerUps.entrySet()) {
            if (!nowPu.containsKey(e.getKey())
                    && w.getAlivePlayers().stream().anyMatch(p -> p.getPosition().equals(e.getValue()))) {
                sound.play("sfx_powerup");
            }
        }
        powerUps = nowPu;

        // player: kena damage, gugur, ganti jenis bomb
        for (Player p : w.getPlayers()) {
            int before = lives.getOrDefault(p.getPlayerId(), p.getLives());
            if (p.getLives() < before) {
                sound.play(p.getLives() <= 0 ? "sfx_player_die" : "sfx_player_hurt");
            }
            lives.put(p.getPlayerId(), p.getLives());
            BombType bt = selectedBomb.get(p.getPlayerId());
            if (bt != null && bt != p.getSelectedBomb()) {
                sound.play("sfx_bomb_select", 0.7f);
            }
            selectedBomb.put(p.getPlayerId(), p.getSelectedBomb());
        }

        // Switch, Gate, Laser Trap
        GameMap map = w.getCurrentMap();
        if (map != null) {
            boolean opened = false, closed = false;
            for (Gate g : map.getGates()) {
                GateState before = gates.get(g);
                GateState s = g.getState();
                if (before == GateState.CLOSED && s != GateState.CLOSED) opened = true;
                if (before != null && before != GateState.CLOSED && s == GateState.CLOSED) closed = true;
                gates.put(g, s);
            }
            if (opened) {
                sound.play("sfx_switch");
                sound.play("sfx_gate", 0.8f);
            } else if (closed) {
                sound.play("sfx_gate", 0.6f);
            }
        }
        LaserState ls = currentLaser(w);
        if (ls == LaserState.WARNING && laserState != LaserState.WARNING) {
            sound.play("sfx_laser_warn", 0.6f);
        }
        laserState = ls;

        // pintu keluar terbuka
        boolean exit = w.allEnemiesDefeated();
        if (exit && !exitOpen) {
            sound.play("sfx_exit_open");
        }
        exitOpen = exit;

        // 10 detik terakhir
        int sec = engine.getTimer().getRemaining();
        if (sec != lastSecond && sec <= 10 && sec > 0) {
            sound.play("sfx_timer_tick");
        }
        lastSecond = sec;
    }

    private void bossSounds(BossEnemy boss) {
        Integer hp = bossHealth.get(boss);
        if (hp != null && boss.getHealth() < hp) {
            sound.play("sfx_boss_hurt");
        }
        bossHealth.put(boss, boss.getHealth());

        BossAttack a = boss.getCurrentAttack();
        if (a != null && a != bossAttack.get(boss)) {
            sound.play("sfx_boss_warning", 0.8f);     // aba-aba serangan
            attackWarning.put(a, true);
        }
        if (a != null && Boolean.TRUE.equals(attackWarning.get(a)) && !a.isWarning()) {
            attackWarning.put(a, false);
            if (a.getPattern() instanceof MissileBarrage) {
                sound.play("sfx_boss_missile");
            } else if (a.getPattern() instanceof LaserSweep) {
                sound.play("sfx_boss_laser");
            } else {
                sound.play("sfx_boss_lightning");      // serangan petir Altair
            }
        }
        bossAttack.put(boss, a);
    }

    private static LaserState currentLaser(GameWorld w) {
        GameMap map = w.getCurrentMap();
        if (map == null) {
            return null;
        }
        List<LaserTrap> lasers = map.getLaserTraps();
        return lasers.isEmpty() ? null : lasers.get(0).getState();
    }
}
