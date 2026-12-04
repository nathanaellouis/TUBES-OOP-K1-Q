package model.enemy;

import core.GameWorld;
import core.WorldFactory;
import core.state.GameMode;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import model.bomb.Explosion;
import model.common.Direction;
import model.common.Position;
import model.map.GameConfig;
import model.map.GameMap;
import model.map.MapLoader;
import model.player.Player;

/** Self-test modul Enemy & Boss di atas map Black Fortress asli. Jalankan dari root repository. */
public class EnemySelfTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        testPatrolRoute();
        testPathFinder();
        testChaseMode();
        testContactAndStrategySwap();
        testNormalEnemyDiesFromExplosion();
        testBossAttackCycle();
        testNoRepeatAndAltairPhaseTwo();
        testAttackShapes();
        testEncounterOrder();
        testWorldFactory();

        System.out.println("Hasil EnemySelfTest -> Lulus: " + passed + ", Gagal: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void cek(boolean ok, String msg) {
        if (ok) {
            passed++;
            System.out.println("[PASS] " + msg);
        } else {
            failed++;
            System.out.println("[FAIL] " + msg);
        }
    }

    private static GameMap map() throws Exception {
        return new MapLoader().loadMap(Path.of("config/maps/black_fortress.txt"), GameConfig.defaults());
    }

    /** World berisi map saja, entity ditambah manual per test. */
    private static GameWorld world(Player... players) throws Exception {
        GameWorld w = new GameWorld();
        w.setCurrentMap(map());
        for (Player p : players) {
            w.addPlayer(p);
        }
        return w;
    }

    private static Position pos(int x, int y) {
        return new Position(x, y);
    }

    private static void testPatrolRoute() throws Exception {
        cek(NormalEnemy.straightRoute(pos(11, 2), map()).equals(List.of(pos(11, 1), pos(11, 8))),
                "Jalur patrol = garis walkable terpanjang lewat spawn (kolom 12)");
        cek(NormalEnemy.straightRoute(pos(2, 3), map()).equals(List.of(pos(1, 3), pos(6, 3))),
                "Jalur patrol berhenti sebelum Gate tertutup");
    }

    private static void testPathFinder() throws Exception {
        GameWorld w = world();
        cek(PathFinder.nextStep(pos(1, 1), pos(3, 3), w).equals(Optional.of(Direction.DOWN)),
                "PathFinder memutari dinding dan block (langkah pertama DOWN)");
        cek(PathFinder.nextStep(pos(1, 1), pos(0, 0), w).isEmpty(), "PathFinder kosong kalau tujuan dinding");
    }

    private static void testChaseMode() throws Exception {
        Player p = new Player(1, pos(12, 1));
        GameWorld w = world(p);
        ChaseMovement chase = new ChaseMovement();
        NormalEnemy e = new NormalEnemy(pos(11, 5), List.of(pos(11, 5), pos(11, 8)), chase);

        chase.nextDirection(e, w);
        cek(chase.getMode() == EnemyMode.PATROL, "Player 5 petak jauhnya: PATROL");

        p.setPosition(pos(11, 3));
        Optional<Direction> d = chase.nextDirection(e, w);
        cek(chase.getMode() == EnemyMode.CHASE && d.equals(Optional.of(Direction.UP)),
                "Player masuk 2 petak: CHASE dan bergerak mendekat");

        p.setPosition(pos(1, 1));
        chase.nextDirection(e, w);
        cek(chase.getMode() == EnemyMode.PATROL, "Player keluar jarak deteksi: kembali PATROL");
    }

    private static void testContactAndStrategySwap() throws Exception {
        Player p = new Player(1, pos(12, 3));
        GameWorld w = world(p);
        NormalEnemy e = new NormalEnemy(pos(11, 3), List.of(pos(11, 3)), new PatrolMovement());
        w.getEnemies().add(e);
        e.setMovement((self, world) -> Optional.of(Direction.RIGHT)); // strategy ditukar saat runtime
        e.update(1.0, w);
        cek(e.getPosition().equals(pos(12, 3)) && p.getLives() == 2, "Enemy menabrak player: player kehilangan 1 nyawa");
    }

    private static void testNormalEnemyDiesFromExplosion() {
        NormalEnemy e = new NormalEnemy(pos(1, 1), List.of(pos(1, 1)), new PatrolMovement());
        e.onExplosionHit(new Explosion(pos(1, 1), 1, null, 1));
        cek(!e.isAlive() && e.getScoreValue() == 100, "Normal Enemy mati oleh 1 Explosion, skor 100");
    }

    private static void testBossAttackCycle() throws Exception {
        Player p = new Player(1, pos(11, 7));
        GameWorld w = world(p);
        Cerberus boss = new Cerberus(pos(9, 7), new Random(1));
        w.getEnemies().add(boss);

        boss.onExplosionHit(new Explosion(pos(9, 7), 1, null, 2));
        cek(boss.getHealth() == 4, "Boss tidak rentan: Explosion tidak memberi damage");

        boss.update(0.1, w);
        BossAttack attack = boss.getCurrentAttack();
        cek(boss.getState() == BossState.WARNING && attack.getTargets().contains(pos(11, 7)),
                "Warning dimulai dan target mencakup posisi player");

        int ticks = 0;
        while (boss.getState() == BossState.WARNING && ticks++ < 20) {
            boss.update(0.1, w);
        }
        cek(ticks >= 9 && ticks <= 11, "Warning berlangsung sekitar 1 detik (" + ticks + " tick)");
        cek(boss.getState() == BossState.ATTACKING && p.getLives() == 2, "Serangan aktif mengurangi 1 nyawa");

        while (boss.getState() == BossState.ATTACKING && ticks++ < 60) {
            boss.update(0.1, w);
        }
        cek(boss.getState() == BossState.COOLDOWN && boss.isVulnerable(), "Setelah serangan: cooldown dan rentan");
        cek(p.getLives() == 2, "Satu aktivasi hanya melukai sekali");

        boss.onExplosionHit(new Explosion(pos(9, 7), 1, null, 2));
        cek(boss.getHealth() == 2 && boss.getCurrentPhase() == 2, "Pumped Bomb: 2 damage, masuk fase 2 di health 2");

        for (int i = 0; i < 41; i++) {
            boss.update(0.1, w);
        }
        cek(!boss.isVulnerable() && boss.getState() == BossState.COOLDOWN, "Rentan hanya 4 detik pertama cooldown");
        for (int i = 0; i < 10; i++) {
            boss.update(0.1, w);
        }
        cek(boss.getState() != BossState.COOLDOWN, "Cooldown selesai setelah 5 detik");
    }

    private static void testNoRepeatAndAltairPhaseTwo() throws Exception {
        GameWorld w = world();
        Cerberus c = new Cerberus(pos(9, 7), new Random(7));
        boolean repeated = false;
        for (int i = 0; i < 50; i++) {
            AttackPattern next = c.selectNextPattern(w);
            repeated |= next == c.lastPattern;
            c.lastPattern = next;
        }
        cek(!repeated, "Pola yang sama tidak dipilih dua kali berturut-turut");

        Altair a = new Altair(pos(9, 7), new Random(7));
        a.currentPhase = 2;
        a.lastPattern = a.selectNextPattern(w);
        cek(a.lastPattern instanceof XBeam && a.selectNextPattern(w) instanceof XBeam,
                "Altair fase 2 hanya memakai X-Beam (boleh berulang karena satu-satunya pola)");
    }

    private static void testAttackShapes() throws Exception {
        GameWorld w = world();
        Cerberus c = new Cerberus(pos(9, 7), new Random(3));
        Set<Position> missiles = new MissileBarrage().computeTargets(c, w, pos(11, 7));
        cek(missiles.size() == 3 && missiles.contains(pos(11, 7)), "Missile Barrage fase 1: 3 petak termasuk posisi player");
        c.currentPhase = 2;
        cek(new MissileBarrage().computeTargets(c, w, pos(11, 7)).size() == 5, "Missile Barrage fase 2: 5 misil");

        Set<Position> x = new XBeam().computeTargets(c, w, pos(4, 3));
        cek(x.size() == 7 && x.contains(pos(4, 2)) && !x.contains(pos(4, 1)) && !x.contains(pos(7, 3)),
                "X-Beam berhenti di Destructible Block dan Gate tertutup");

        c.direction = Direction.RIGHT;
        Set<Position> sweep = new LaserSweep().computeTargets(c, w, pos(11, 7));
        cek(sweep.contains(pos(11, 7)) && sweep.contains(pos(11, 8)), "Laser Sweep fase 2: dua baris berdekatan");
    }

    private static void testEncounterOrder() throws Exception {
        GameWorld w = world();
        BossEncounter enc = new BossEncounter(pos(9, 7), new Random(1));
        w.setBossEncounter(enc);
        w.getEnemies().add(enc.getCurrent());
        cek(enc.getCurrent() instanceof Cerberus, "Boss pertama Cerberus");

        enc.getCurrent().vulnerable = true;
        enc.getCurrent().takeDamage(4);
        enc.onBossDefeated(w);
        cek(enc.getCurrent() instanceof Altair && w.getEnemies().getAll().contains(enc.getCurrent()),
                "Cerberus kalah: Altair muncul di arena yang sama");

        enc.getCurrent().vulnerable = true;
        enc.getCurrent().takeDamage(4);
        enc.onBossDefeated(w);
        cek(enc.isCleared() && w.allEnemiesDefeated(), "Kedua boss kalah: encounter selesai");
    }

    private static void testWorldFactory() throws Exception {
        GameWorld w = WorldFactory.create(map(), GameMode.LOCAL_COOP);
        long chasers = w.getEnemies().ofType(NormalEnemy.class).stream()
                .filter(e -> e.getMovement() instanceof ChaseMovement).count();
        cek(w.getEnemies().ofType(NormalEnemy.class).size() == 5 && chasers == 3, "5 Normal Enemy: 3 chase, 2 patrol");
        cek(w.getBossEncounter().getCurrent().getPosition().equals(pos(9, 7)), "Cerberus di titik spawn boss");
        cek(w.getPlayers().size() == 2 && !w.getPlayers().get(0).getPosition().equals(w.getPlayers().get(1).getPosition()),
                "Co-op: 2 player di petak berbeda");
    }
}
