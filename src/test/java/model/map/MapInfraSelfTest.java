package model.map;

import java.awt.event.KeyEvent;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import core.state.InputAction;
import core.input.ControlScheme;
import exception.InvalidMapException;
import exception.MapLoadException;
import model.block.DestructibleBlock;
import model.common.Damageable;
import model.common.Entity;
import model.common.EntityRegistry;
import model.common.OccupancyView;
import model.common.Position;

/**
 * Pengujian modul Map &amp; Infra tanpa dependensi eksternal (JUnit butuh unduhan).
 * Jalankan: make test
 */
public final class MapInfraSelfTest {

    private static final Path MAP = Path.of("config/maps/black_fortress.txt");
    private static int passed = 0;
    private static final List<String> failures = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        // Log INFO dimatikan agar output test terbaca; set -Dtest.verbose=true untuk melihatnya.
        if (!Boolean.getBoolean("test.verbose")) {
            java.util.logging.Logger root = java.util.logging.Logger.getLogger("");
            root.setLevel(java.util.logging.Level.WARNING);
            for (java.util.logging.Handler h : root.getHandlers()) {
                h.setLevel(java.util.logging.Level.WARNING);
            }
        }
        run("Black Fortress valid & termuat", MapInfraSelfTest::loadsBlackFortress);
        run("Validator: ukuran salah", MapInfraSelfTest::rejectsWrongSize);
        run("Validator: jumlah spawn salah", MapInfraSelfTest::rejectsWrongSpawnCounts);
        run("Validator: tepi bolong, Gate 'g', Gate tanpa Switch", MapInfraSelfTest::rejectsGateAndBorderProblems);
        run("Validator: tanpa Remote Detonator", MapInfraSelfTest::rejectsMissingRemote);
        run("Validator: exit terkurung", MapInfraSelfTest::rejectsUnreachableExit);
        run("Validator: Gate hanya dianggap terbuka kalau Switch tercapai", MapInfraSelfTest::gateNeedsReachableSwitch);
        run("Loader: karakter asing, simbol runtime, @drop salah", MapInfraSelfTest::loaderRejectsBadInput);
        run("Loader: format berspasi & pipa", MapInfraSelfTest::loaderAcceptsSpacedFormat);
        run("traceBlast berhenti di block", MapInfraSelfTest::blastStopsAtBlocks);
        run("traceBlast: Gate CLOSED menahan, OPEN meneruskan", MapInfraSelfTest::blastAndGates);
        run("destroyBlockAt + drop jaminan", MapInfraSelfTest::destroyBlock);
        run("SecuritySystem: timeline 6 detik", MapInfraSelfTest::securityTimeline);
        run("SecuritySystem: injak ulang mereset timer", MapInfraSelfTest::securityRetrigger);
        run("SecuritySystem: delta besar tidak melewatkan event", MapInfraSelfTest::securityLargeDelta);
        run("Gate menunggu petak kosong", MapInfraSelfTest::gateWaitsUntilEmpty);
        run("LaserTrap: 1 damage per periode, co-op, invulnerable", MapInfraSelfTest::laserDamageRules);
        run("Restart mengembalikan map", MapInfraSelfTest::resetRestoresMap);
        run("findNearestWalkable untuk respawn", MapInfraSelfTest::nearestWalkable);
        run("Concurrency: destroyBlockAt paralel", MapInfraSelfTest::concurrentDestroy);
        run("Concurrency: trigger vs update paralel", MapInfraSelfTest::concurrentSecurity);
        run("ControlScheme P1/P2", MapInfraSelfTest::controlSchemes);
        run("Grid & EntityRegistry generik", MapInfraSelfTest::genericContainers);
        run("GameConfig default & file", MapInfraSelfTest::gameConfig);

        System.out.println();
        System.out.println("Lulus: " + passed + ", gagal: " + failures.size());
        if (!failures.isEmpty()) {
            failures.forEach(f -> System.out.println("  GAGAL " + f));
            System.exit(1);
        }
    }

    // ================================================================== test

    static void loadsBlackFortress() throws Exception {
        GameMap map = loadDefault();
        eq("Black Fortress", map.getName(), "nama");
        eq(14, map.getWidth(), "lebar");
        eq(10, map.getHeight(), "tinggi");
        eq(new Position(1, 1), map.getPlayerSpawn(), "spawn player");
        eq(new Position(9, 7), map.getBossSpawn(), "spawn boss");
        eq(new Position(12, 1), map.getExitPosition(), "exit");
        eq(5, map.getEnemySpawns().size(), "jumlah spawn enemy");
        eq(2, map.getGates().size(), "gate");
        eq(3, map.getLaserTraps().size(), "laser");
        eq(2, map.getSwitches().size(), "switch");
        eq(4, map.tilesOfType(DestructibleBlock.class).size(), "destructible");
        check(map.getGates().stream().allMatch(Gate::isClosed), "gate mulai CLOSED");
        check(map.getLaserTraps().stream().allMatch(LaserTrap::isActive), "laser mulai ACTIVE");
        eq(5, map.getSecuritySystem().listenerCount(), "listener = 2 gate + 3 laser");
        check(map.isWalkable(map.getPlayerSpawn()), "spawn player walkable");
        check(!map.isWalkable(new Position(0, 0)), "pojok tidak walkable");
        check(!map.isWalkable(new Position(-1, 3)), "luar map tidak walkable");
        check(!map.canPlaceBomb(new Position(4, 1)), "tidak bisa bomb di atas block");
    }

    static void rejectsWrongSize() throws Exception {
        List<String> rows = new ArrayList<>(blackFortressRows());
        rows.remove(rows.size() - 1);
        List<String> v = violations(rows, Map.of());
        check(v.stream().anyMatch(s -> s.contains("10 baris")), "pesan ukuran: " + v);
        eq(1, v.size(), "hanya pesan ukuran yang dilaporkan");
    }

    static void rejectsWrongSpawnCounts() throws Exception {
        List<String> rows = new ArrayList<>(blackFortressRows());
        rows.set(2, rows.get(2).replace('E', '.'));          // 4 enemy
        rows.set(8, rows.get(8).replaceFirst("\\.", "P"));   // 2 player
        List<String> v = violations(rows, remoteDrop());
        check(v.stream().anyMatch(s -> s.contains("Normal Enemy") && s.contains("ditemukan 4")), "enemy: " + v);
        check(v.stream().anyMatch(s -> s.contains("Player") && s.contains("ditemukan 2")), "player: " + v);
    }

    static void rejectsGateAndBorderProblems() throws Exception {
        List<String> rows = new ArrayList<>(blackFortressRows());
        rows.set(0, "#.############");                          // tepi bolong
        rows.set(3, rows.get(3).replace('G', 'g').replace('S', '.'));
        rows.set(7, rows.get(7).replace('S', '.'));             // tidak ada switch
        List<String> v = violations(rows, remoteDrop());
        check(v.stream().anyMatch(s -> s.contains("Tepi map")), "tepi: " + v);
        check(v.stream().anyMatch(s -> s.contains("harus dimulai CLOSED")), "gate g: " + v);
        check(v.stream().anyMatch(s -> s.contains("tidak ada Switch")), "switch: " + v);
    }

    static void rejectsMissingRemote() throws Exception {
        List<String> v = violations(blackFortressRows(), Map.of());
        check(v.stream().anyMatch(s -> s.contains("Remote Detonator")), "remote: " + v);
    }

    static void rejectsUnreachableExit() throws Exception {
        List<String> rows = new ArrayList<>(blackFortressRows());
        // Kurung X (baris 2 kolom 13) dengan '#'.
        rows.set(1, "#P..D...L..#X#");
        rows.set(2, "#.##.##.##.E##");
        List<String> v = violations(rows, remoteDrop());
        check(v.stream().anyMatch(s -> s.contains("pintu keluar")), "exit: " + v);
    }

    static void gateNeedsReachableSwitch() throws Exception {
        // Satu-satunya jalan ke Boss lewat Gate, dan Switch berada DI BALIK Gate itu.
        List<String> rows = List.of(
                "##############",
                "#P..D.......X#",
                "#.E.E.E.E.E..#",
                "#..........r.#",
                "#############G",
                "#############.",
                "#############.",
                "############S#",
                "############B#",
                "##############");
        // Tepi sengaja bolong di kanan; yang dicek di sini hanya jalur.
        List<String> v = new ArrayList<>();
        MapDefinition def = new MapLoader().parse("t", rows);
        List<String> all = new MapValidator().findViolations(def);
        for (String s : all) {
            if (s.contains("area Boss")) {
                v.add(s);
            }
        }
        eq(1, v.size(), "boss tak tercapai karena switch di balik gate: " + all);
    }

    static void loaderRejectsBadInput() {
        MapLoader loader = new MapLoader();
        expectThrows(MapLoadException.class, () -> loader.parse("t", List.of("#Z#")), "karakter asing");
        expectThrows(MapLoadException.class, () -> loader.parse("t", List.of("#*#")), "simbol runtime");
        expectThrows(MapLoadException.class, () -> loader.parse("t", List.of("@drop 2 x r", "###")), "drop non-angka");
        expectThrows(MapLoadException.class, () -> loader.parse("t", List.of("@drop 2 5 D", "###")), "drop bukan power-up");
        expectThrows(MapLoadException.class, () -> loader.parse("t", List.of("@foo", "###")), "directive asing");
        expectThrows(MapLoadException.class, () -> loader.load(Path.of("tidak/ada.txt")), "file tak ada");
        expectThrows(InvalidMapException.class, () -> {
            MapDefinition d = loader.parse("t", blackFortressRows());
            new MapValidator().validate(d); // tanpa @drop r
        }, "InvalidMapException");
    }

    static void loaderAcceptsSpacedFormat() throws Exception {
        List<String> spaced = new ArrayList<>();
        for (String r : blackFortressRows()) {
            spaced.add("| " + String.join(" | ", r.split("")) + " |");
        }
        MapDefinition def = new MapLoader().parse("spaced", spaced);
        eq(blackFortressRows(), def.rows(), "baris sama setelah spasi & pipa dibuang");
    }

    static void blastStopsAtBlocks() throws Exception {
        GameMap map = loadDefault();
        BlastTrace t = map.traceBlast(new Position(1, 1), 3);
        // kanan: (2,1),(3,1) lalu D di (4,1). bawah: (1,2),(1,3) lalu # di (1,4).
        eq(List.of(new Position(1, 1), new Position(1, 2), new Position(1, 3),
                new Position(2, 1), new Position(3, 1)), sorted(t.affected()), "area");
        check(!t.covers(new Position(4, 1)), "petak D bukan bagian area");
        check(t.blocksHit().stream().anyMatch(b -> b.getPosition().equals(new Position(4, 1))), "D tercatat");
        eq(4, t.blocksHit().size(), "4 arah berhenti di block");

        BlastTrace zero = map.traceBlast(new Position(1, 1), 0);
        eq(List.of(new Position(1, 1)), zero.affected(), "range 0 hanya pusat");
    }

    static void blastAndGates() throws Exception {
        GameMap map = loadDefault();
        Position left = new Position(6, 3);   // kiri Gate (7,3)
        Position beyond = new Position(8, 3);
        check(!map.traceBlast(left, 3).covers(beyond), "gate CLOSED menahan");
        check(!map.traceBlast(left, 3).covers(new Position(7, 3)), "petak gate CLOSED bukan area");
        map.getSecuritySystem().trigger();
        check(map.traceBlast(left, 3).covers(new Position(7, 3)), "gate OPEN dilewati");
        check(map.traceBlast(left, 3).covers(beyond), "ledakan menembus gate OPEN");
    }

    static void destroyBlock() throws Exception {
        GameMap map = loadDefault();
        Position d = new Position(4, 1);
        Optional<BlockDestroyed> r = map.destroyBlockAt(d, false);
        check(r.isPresent(), "D hancur oleh bomb normal");
        eq(Optional.of(MapSymbol.POWERUP_REMOTE), r.get().drop(), "drop jaminan r");
        check(map.getTile(d) instanceof FloorTile, "jadi FloorTile");
        check(map.isWalkable(d), "bisa dilalui setelah hancur");
        check(map.destroyBlockAt(d, true).isEmpty(), "tidak hancur dua kali");
        check(map.destroyBlockAt(new Position(0, 0), true).isEmpty(), "indestructible tetap");
        Optional<BlockDestroyed> other = map.destroyBlockAt(new Position(1, 5), false);
        check(other.isPresent() && other.get().drop().isEmpty(), "D lain tanpa drop jaminan");
        eq(2, map.tilesOfType(DestructibleBlock.class).size(), "jumlah D tersisa");
    }

    static void securityTimeline() throws Exception {
        GameMap map = loadDefault();
        SecuritySystem sec = map.getSecuritySystem();
        map.onPlayerEnter(new Position(4, 3)); // Switch baris 4 kolom 5
        eq(SecuritySystem.Phase.DISABLED, sec.getPhase(), "fase disabled");
        allGates(map, GateState.OPEN);
        allLasers(map, LaserState.INACTIVE);
        check(map.getGates().stream().allMatch(Gate::isWalkable), "gate terbuka bisa dilewati");

        map.update(4.9);
        allLasers(map, LaserState.INACTIVE);
        map.update(0.1);  // t = 5.0
        eq(SecuritySystem.Phase.WARNING, sec.getPhase(), "warning pada detik 5");
        allLasers(map, LaserState.WARNING);
        eq('!', map.getLaserTraps().get(0).getSymbol(), "simbol warning");
        allGates(map, GateState.OPEN);

        map.update(1.0);  // t = 6.0
        eq(SecuritySystem.Phase.ARMED, sec.getPhase(), "armed kembali");
        allLasers(map, LaserState.ACTIVE);
        allGates(map, GateState.CLOSED); // tidak ada okupansi -> langsung tertutup di tick yang sama
    }

    static void securityRetrigger() throws Exception {
        GameMap map = loadDefault();
        SecuritySystem sec = map.getSecuritySystem();
        sec.trigger();
        map.update(5.5);
        allLasers(map, LaserState.WARNING);
        sec.trigger();
        eq(SecuritySystem.Phase.DISABLED, sec.getPhase(), "kembali disabled");
        allLasers(map, LaserState.INACTIVE);
        check(Math.abs(sec.getRemainingSeconds() - 6.0) < 1e-9, "timer kembali 6 detik");
        map.update(5.9);
        allGates(map, GateState.OPEN);
        map.update(0.2);
        allGates(map, GateState.CLOSED);
        eq(2, sec.getActivationCount(), "dua aktivasi");
    }

    static void securityLargeDelta() {
        SecuritySystem sec = new SecuritySystem(6, 1);
        List<String> events = new ArrayList<>();
        sec.addListener(new SecurityListener() {
            public void onSecurityDisabled() { events.add("D"); }
            public void onSecurityWarning() { events.add("W"); }
            public void onSecurityRestored() { events.add("R"); }
        });
        sec.trigger();
        sec.update(10);
        eq(List.of("D", "W", "R"), events, "urutan event");
        sec.update(1);
        eq(3, events.size(), "armed tidak memicu event lagi");
    }

    static void gateWaitsUntilEmpty() throws Exception {
        GameMap map = loadDefault();
        Position gatePos = new Position(7, 3);
        FakeWorld world = new FakeWorld();
        map.bindOccupancy(world);
        map.getSecuritySystem().trigger();
        world.occupied.add(gatePos);
        map.update(6.0);
        Gate gate = (Gate) map.getTile(gatePos);
        eq(GateState.CLOSING, gate.getState(), "gate tertahan karena terisi");
        check(gate.isWalkable() && !gate.blocksExplosion(), "CLOSING bersifat seperti OPEN");
        eq('g', gate.getSymbol(), "simbol g selama CLOSING");
        map.update(0.05);
        eq(GateState.CLOSING, gate.getState(), "masih tertahan");
        world.occupied.clear();
        map.update(0.05);
        eq(GateState.CLOSED, gate.getState(), "menutup setelah kosong");

        // Injak switch saat CLOSING membatalkan penutupan.
        map.getSecuritySystem().trigger();
        world.occupied.add(gatePos);
        map.update(6.0);
        map.getSecuritySystem().trigger();
        eq(GateState.OPEN, gate.getState(), "CLOSING dibatalkan oleh switch");
    }

    static void laserDamageRules() throws Exception {
        GameMap map = loadDefault();
        FakeWorld world = new FakeWorld();
        map.bindOccupancy(world);
        Position laser = new Position(8, 1);
        FakePlayer p1 = new FakePlayer();
        FakePlayer p2 = new FakePlayer();
        world.players.put(laser, List.of(p1, p2));

        map.update(0.05);
        map.update(0.05);
        map.update(0.05);
        eq(1, p1.damageTaken, "P1 sekali saja per periode");
        eq(1, p2.damageTaken, "P2 juga sekali (co-op)");

        // Periode baru setelah switch selesai.
        map.getSecuritySystem().trigger();
        map.update(3.0);
        eq(1, p1.damageTaken, "aman saat INACTIVE");
        map.update(3.0);
        eq(2, p1.damageTaken, "kena lagi di periode aktif baru");

        // Player invulnerable tidak dihitung sudah kena.
        GameMap map2 = loadDefault();
        map2.bindOccupancy(world);
        FakePlayer ghost = new FakePlayer();
        ghost.invulnerable = true;
        world.players.put(laser, List.of(ghost));
        map2.update(0.05);
        eq(0, ghost.damageTaken, "invulnerable tidak kena");
        ghost.invulnerable = false;
        map2.update(0.05);
        eq(1, ghost.damageTaken, "kena setelah kebal habis, periode sama");
    }

    static void resetRestoresMap() throws Exception {
        GameMap map = loadDefault();
        map.destroyBlockAt(new Position(4, 1), false);
        map.getSecuritySystem().trigger();
        map.reset();
        check(map.getTile(new Position(4, 1)) instanceof DestructibleBlock, "block kembali");
        allGates(map, GateState.CLOSED);
        allLasers(map, LaserState.ACTIVE);
        eq(SecuritySystem.Phase.ARMED, map.getSecuritySystem().getPhase(), "fase awal");
        eq(5, map.getSecuritySystem().listenerCount(), "listener tidak dobel");
        eq(0, map.getSecuritySystem().getActivationCount(), "counter reset");
    }

    static void nearestWalkable() throws Exception {
        GameMap map = loadDefault();
        Position spawn = map.getPlayerSpawn();
        eq(Optional.of(spawn), map.findNearestWalkable(spawn, p -> true), "spawn kosong");
        Optional<Position> alt = map.findNearestWalkable(spawn, p -> !p.equals(spawn));
        check(alt.isPresent() && alt.get().manhattanDistance(spawn) == 1, "tetangga terdekat: " + alt);
    }

    static void concurrentDestroy() throws Exception {
        for (int round = 0; round < 50; round++) {
            GameMap map = loadDefault();
            Position d = new Position(8, 5);
            AtomicInteger wins = new AtomicInteger();
            CountDownLatch go = new CountDownLatch(1);
            ExecutorService pool = Executors.newFixedThreadPool(8);
            for (int i = 0; i < 8; i++) {
                pool.submit(() -> {
                    go.await();
                    if (map.destroyBlockAt(d, false).isPresent()) {
                        wins.incrementAndGet();
                    }
                    return null;
                });
            }
            go.countDown();
            pool.shutdown();
            check(pool.awaitTermination(5, TimeUnit.SECONDS), "selesai");
            eq(1, wins.get(), "hanya satu explosion yang menghancurkan block (ronde " + round + ")");
        }
    }

    static void concurrentSecurity() throws Exception {
        GameMap map = loadDefault();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        AtomicInteger errors = new AtomicInteger();
        pool.submit(() -> {
            try {
                for (int i = 0; i < 20_000; i++) {
                    map.update(0.01);
                }
            } catch (RuntimeException e) {
                errors.incrementAndGet();
            }
        });
        pool.submit(() -> {
            try {
                for (int i = 0; i < 2_000; i++) {
                    map.onPlayerEnter(new Position(4, 7));
                }
            } catch (RuntimeException e) {
                errors.incrementAndGet();
            }
        });
        pool.shutdown();
        check(pool.awaitTermination(10, TimeUnit.SECONDS), "selesai");
        eq(0, errors.get(), "tanpa exception");
        map.update(10); // habiskan sisa periode
        eq(SecuritySystem.Phase.ARMED, map.getSecuritySystem().getPhase(), "akhirnya armed");
        allLasers(map, LaserState.ACTIVE);
        allGates(map, GateState.CLOSED);
    }

    static void controlSchemes() {
        ControlScheme p1 = ControlScheme.player1();
        ControlScheme p2 = ControlScheme.player2();
        ControlScheme.ensureNoConflict(p1, p2);
        eq(0, p1.getPlayerIndex(), "index P1");
        eq(1, p2.getPlayerIndex(), "index P2");

        int[] p1Keys = {KeyEvent.VK_W, KeyEvent.VK_A, KeyEvent.VK_S, KeyEvent.VK_D, KeyEvent.VK_B,
                KeyEvent.VK_F, KeyEvent.VK_E, KeyEvent.VK_R, KeyEvent.VK_Q};
        int[] p2Keys = {KeyEvent.VK_UP, KeyEvent.VK_LEFT, KeyEvent.VK_DOWN, KeyEvent.VK_RIGHT, KeyEvent.VK_L,
                KeyEvent.VK_I, KeyEvent.VK_K, KeyEvent.VK_J, KeyEvent.VK_H};
        InputAction[] expected = {InputAction.MOVE_UP, InputAction.MOVE_LEFT, InputAction.MOVE_DOWN,
                InputAction.MOVE_RIGHT, InputAction.PLACE_BOMB, InputAction.SELECT_NORMAL,
                InputAction.SELECT_PUMPED, InputAction.SELECT_REMOTE, InputAction.DETONATE};
        for (int i = 0; i < expected.length; i++) {
            eq(Optional.of(expected[i]), p1.resolve(p1Keys[i]), "P1 " + KeyEvent.getKeyText(p1Keys[i]));
            eq(Optional.of(expected[i]), p2.resolve(p2Keys[i]), "P2 " + KeyEvent.getKeyText(p2Keys[i]));
            check(p2.resolve(p1Keys[i]).isEmpty(), "tombol P1 bukan milik P2");
        }
        check(p1.resolve(ControlScheme.PAUSE_KEY).isEmpty(), "Esc tidak di-resolve (dicek terpisah)");
        check(ControlScheme.isPauseKey(KeyEvent.VK_ESCAPE), "Esc = pause");
        eq(Optional.of(KeyEvent.VK_B), p1.keyFor(InputAction.PLACE_BOMB), "keyFor");
        eq(2, ControlScheme.forPlayers(2).size(), "co-op 2 skema");
        eq(10, p1.describe().size(), "9 aksi + pause");
        expectThrows(IllegalArgumentException.class, () -> ControlScheme.forPlayers(3), "3 pemain");
        expectThrows(IllegalStateException.class, () -> ControlScheme.ensureNoConflict(p1, p1), "bentrok");
    }

    static void genericContainers() {
        Grid<Integer> g = Grid.filled(3, 2, 0);
        g.set(new Position(2, 1), 7);
        eq(7, g.get(new Position(2, 1)), "grid set/get");
        check(g.find(new Position(3, 0)).isEmpty(), "find di luar");
        eq(List.of(new Position(2, 1)), g.positionsWhere(v -> v == 7), "positionsWhere");
        expectThrows(IndexOutOfBoundsException.class, () -> g.get(new Position(-1, 0)), "bounds");

        EntityRegistry<Entity> reg = new EntityRegistry<>();
        Dummy a = new Dummy(new Position(1, 1));
        Special b = new Special(new Position(1, 1));
        reg.add(a);
        reg.add(b);
        eq(2, reg.at(new Position(1, 1)).size(), "dua di satu petak");
        eq(1, reg.ofType(Special.class).size(), "ofType");
        a.deactivate();
        eq(1, reg.removeInactive(), "hapus yang tidak aktif");
        eq(1, reg.size(), "sisa satu");
    }

    static void gameConfig() throws Exception {
        GameConfig def = GameConfig.defaults();
        eq(300, def.getTimerSeconds(), "timer default");
        eq(6.0, def.getSecurityDisableSeconds(), "disable default");
        GameConfig file = GameConfig.load(Path.of("config/game.properties"));
        eq(Path.of("config/maps/black_fortress.txt"), file.getMapPath(), "map path");
        eq(42, def.get("tidak.ada", Integer::parseInt, 42), "fallback generik");
        GameConfig missing = GameConfig.load(Path.of("tidak/ada.properties"));
        eq(300, missing.getTimerSeconds(), "file tak ada -> default");
    }

    // ================================================================ helper

    static GameMap loadDefault() throws MapLoadException {
        return new MapLoader().loadMap(MAP, GameConfig.defaults());
    }

    static List<String> blackFortressRows() throws MapLoadException {
        return new MapLoader().load(MAP).rows();
    }

    static Map<Position, MapSymbol> remoteDrop() {
        return Map.of(new Position(4, 1), MapSymbol.POWERUP_REMOTE);
    }

    static List<String> violations(List<String> rows, Map<Position, MapSymbol> drops) {
        return new MapValidator().findViolations(new MapDefinition("t", rows, drops));
    }

    static List<Position> sorted(List<Position> ps) {
        List<Position> copy = new ArrayList<>(ps);
        copy.sort((a, b) -> a.x() != b.x() ? Integer.compare(a.x(), b.x()) : Integer.compare(a.y(), b.y()));
        return copy;
    }

    static void allGates(GameMap map, GateState s) {
        for (Gate g : map.getGates()) {
            eq(s, g.getState(), "gate " + g.getPosition());
        }
    }

    static void allLasers(GameMap map, LaserState s) {
        for (LaserTrap l : map.getLaserTraps()) {
            eq(s, l.getState(), "laser " + l.getPosition());
        }
    }

    // ============================================================ fake objek

    static final class FakeWorld implements OccupancyView {
        final java.util.Set<Position> occupied = java.util.concurrent.ConcurrentHashMap.newKeySet();
        final Map<Position, List<FakePlayer>> players = new java.util.concurrent.ConcurrentHashMap<>();

        public boolean isOccupied(Position p) {
            return occupied.contains(p) || !players.getOrDefault(p, List.of()).isEmpty();
        }

        public List<? extends Damageable> playersAt(Position p) {
            return players.getOrDefault(p, List.of());
        }
    }

    static final class FakePlayer implements Damageable {
        int damageTaken = 0;
        boolean invulnerable = false;

        public boolean takeDamage(int amount) {
            if (invulnerable) {
                return false;
            }
            damageTaken += amount;
            return true;
        }

        public boolean isAlive() {
            return true;
        }
    }

    static class Dummy extends Entity {
        Dummy(Position p) { super(p); }
        public String getSpriteKey() { return "dummy"; }
        public char getSymbol() { return '?'; }
    }

    static final class Special extends Dummy {
        Special(Position p) { super(p); }
    }

    // ============================================================= mini-runner

    interface TestBody {
        void run() throws Exception;
    }

    static void run(String name, TestBody body) {
        try {
            body.run();
            passed++;
            System.out.println("  ok   " + name);
        } catch (AssertionError | Exception e) {
            failures.add(name + ": " + e.getMessage());
            System.out.println("  GAGAL " + name + ": " + e.getMessage());
        }
    }

    static void check(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError(msg);
        }
    }

    static void eq(Object expected, Object actual, String msg) {
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError(msg + " -> diharapkan " + expected + ", didapat " + actual);
        }
    }

    static void expectThrows(Class<? extends Throwable> type, TestBody body, String msg) {
        try {
            body.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) {
                return;
            }
            throw new AssertionError(msg + ": exception salah " + t);
        }
        throw new AssertionError(msg + ": tidak ada exception " + type.getSimpleName());
    }

    private MapInfraSelfTest() {
    }
}
