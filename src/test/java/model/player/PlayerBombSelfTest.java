package model.player;

import core.GameWorld;
import exception.InvalidActionException;
import java.lang.reflect.Field;
import model.bomb.Bomb;
import model.bomb.BombFactory;
import model.bomb.Explosion;
import model.bomb.NormalBomb;
import model.bomb.PumpedBomb;
import model.bomb.RemoteBomb;
import model.common.Direction;
import model.common.Position;
import model.map.FloorTile;
import model.map.GameConfig;
import model.map.GameMap;
import model.map.MapDefinition;
import model.map.MapLoader;
import model.powerup.BombUp;
import model.powerup.FireUp;
import model.powerup.Heart;
import model.powerup.PowerUp;
import model.powerup.PowerUpFactory;
import model.powerup.PowerUpType;
import model.powerup.RemoteDetonator;
import model.powerup.SpeedUp;

public class PlayerBombSelfTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        testAwalPlayerDanBomb();
        testGerakDanKapasitasBomb();
        testJenisBombDanFactory();
        testPowerUpDanBatasMaksimum();
        testTriggerSekaliSaja();
        testBombKick();

        System.out.println("========================================");
        System.out.println("Hasil Test -> Lulus: " + passed + ", Gagal: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void cek(boolean kondisi, String pesan) {
        if (kondisi) {
            passed++;
            System.out.println("[PASS] " + pesan);
        } else {
            failed++;
            System.out.println("[FAIL] " + pesan);
        }
    }

    private static GameWorld buatWorldDummy() {
        GameWorld world = new GameWorld();
        try {
            MapLoader loader = new MapLoader();
            // Layout 14x10 sederhana untuk tes lokal
            String[] baris = {
                "##############",
                "#P...........#",
                "#..D.........#",
                "#....E.......#",
                "#....E.......#",
                "#....E.......#",
                "#....E.......#",
                "#....E...B...#",
                "#..........X.#",
                "##############"
            };
            MapDefinition def = loader.parse("TestMap", java.util.List.of(baris));
            GameMap map = GameMap.fromDefinition(def, GameConfig.defaults());
            world.setCurrentMap(map);
        } catch (Exception e) {
            System.out.println("[INFO] Map dummy gagal dibuat, lanjut pakai world kosong: " + e.getMessage());
        }
        return world;
    }

    private static void testAwalPlayerDanBomb() {
        Player p1 = new Player(1, new Position(1, 1));
        cek(p1.getLives() == 3, "Nyawa awal Player = 3");
        cek(p1.getBombCapacity() == 1, "Kapasitas bomb awal = 1");
        cek(p1.getBlastRange() == 1, "Blast range awal = 1");
        cek(p1.getSelectedBomb() == BombType.NORMAL, "Bomb default = NORMAL");
        cek("player_1".equals(p1.getSpriteKey()), "Sprite key Player 1 = player_1");
    }

    private static void testGerakDanKapasitasBomb() {
        GameWorld world = buatWorldDummy();
        Player p1 = new Player(1, new Position(1, 1));
        world.addPlayer(p1);

        try {
            Bomb b1 = p1.placeBomb(world);
            cek(b1 != null && b1.getType() == BombType.NORMAL, "Pasang NormalBomb di posisi player");
            cek(p1.getActiveBombs() == 1, "activeBombs bertambah jadi 1");

            boolean gagalPasangKedua = false;
            try {
                p1.placeBomb(world);
            } catch (InvalidActionException e) {
                gagalPasangKedua = true;
            }
            cek(gagalPasangKedua, "Lempar InvalidActionException saat kapasitas bomb penuh");

            // Player bisa keluar dari petak bomb yang baru ia pasang
            boolean bisaKeluar = p1.move(Direction.RIGHT, world);
            cek(bisaKeluar && p1.getPosition().equals(new Position(2, 1)), "Player keluar dari petak bomb ke (2,1)");

            // Setelah keluar, player tidak boleh masuk lagi ke petak bomb aktif
            boolean bisaMasukLagi = p1.move(Direction.LEFT, world);
            cek(!bisaMasukLagi && p1.getPosition().equals(new Position(2, 1)), "Player tidak bisa masuk lagi ke petak bomb");

            // Saat bomb meledak, activeBombs kembali berkurang
            b1.trigger(world);
            cek(p1.getActiveBombs() == 0, "activeBombs kembali 0 setelah bomb meledak");
        } catch (InvalidActionException e) {
            cek(false, "Tidak seharusnya gagal pasang bomb pertama: " + e.getMessage());
        }
    }

    private static void testJenisBombDanFactory() {
        Player owner = new Player(1, new Position(2, 2));
        owner.increaseRange(); // range jadi 2
        owner.increaseRange(); // range jadi 3

        Bomb normal = BombFactory.create(BombType.NORMAL, owner, new Position(2, 2));
        Bomb pumped = BombFactory.create(BombType.PUMPED, owner, new Position(2, 2));
        Bomb remote = BombFactory.create(BombType.REMOTE, owner, new Position(2, 2));

        cek(normal instanceof NormalBomb && normal.getBlastRange() == 3 && normal.getBossDamage() == 1,
                "NormalBomb range ikut player (3) dan boss damage = 1");
        cek(pumped instanceof PumpedBomb && pumped.getBlastRange() == 5 && pumped.getBossDamage() == 2,
                "PumpedBomb range +2 (5) dan boss damage = 2");
        cek(remote instanceof RemoteBomb && !remote.isReadyToExplode(),
                "RemoteBomb tidak meledak otomatis lewat fuse");
        cek(!"bomb_normal".equals(pumped.getSpriteKey())
                && !"bomb_pumped".equals(remote.getSpriteKey())
                && !"bomb_normal".equals(remote.getSpriteKey()),
                "Sprite key ketiga jenis bomb berbeda");
    }

    private static void testPowerUpDanBatasMaksimum() {
        Player p = new Player(1, new Position(1, 1));

        for (int i = 0; i < 10; i++) {
            PowerUp upCap = PowerUpFactory.create(PowerUpType.BOMB_UP, new Position(1, 1));
            upCap.applyTo(p);

            PowerUp upFire = PowerUpFactory.create(PowerUpType.FIRE_UP, new Position(1, 1));
            upFire.applyTo(p);

            PowerUp upHeart = PowerUpFactory.create(PowerUpType.HEART, new Position(1, 1));
            upHeart.applyTo(p);

            PowerUp upSpeed = PowerUpFactory.create(PowerUpType.SPEED_UP, new Position(1, 1));
            upSpeed.applyTo(p);
        }

        PowerUp upRemote = PowerUpFactory.create(PowerUpType.REMOTE_DETONATOR, new Position(1, 1));
        upRemote.applyTo(p);

        cek(p.getBombCapacity() == 3, "Kapasitas bomb dibatasi maksimal 3");
        cek(p.getBlastRange() == 5, "Blast range dibatasi maksimal 5");
        cek(p.getLives() == 5, "Nyawa dibatasi maksimal 5");
        cek(p.isRemoteUnlocked(), "Remote Detonator terbuka");
        cek(p.getSpeed() <= Player.BASE_SPEED * 2 + 0.0001, "Kecepatan dibatasi maksimal +100% dari baseSpeed");
    }

    private static void testTriggerSekaliSaja() {
        GameWorld world = buatWorldDummy();
        Player owner = new Player(1, new Position(2, 2));
        Bomb b = BombFactory.create(BombType.NORMAL, owner, new Position(2, 2));

        Explosion pertama = b.trigger(world);
        Explosion kedua = b.trigger(world);

        cek(pertama != null, "Trigger pertama menghasilkan Explosion");
        cek(kedua == null, "Trigger kedua mengembalikan null (tidak meledak 2x)");
    }

    private static void testBombKick() {
        GameWorld world = buatWorldDummy();
        Player p = new Player(1, new Position(2, 1));
        world.addPlayer(p);

        try {
            Bomb bomb = BombFactory.create(BombType.NORMAL, p, new Position(3, 1));
            world.addBomb(bomb);

            // p berada di (2, 1), menghadap ke kanan ke bomb di (3, 1)
            boolean ditendang = p.tryKick(Direction.RIGHT, world);
            cek(ditendang && bomb.isSliding(), "Player berhasil menendang bomb ke kanan");

            // Majukan langkah geser bomb
            for (int i = 0; i < 5; i++) {
                paksaCooldownSlideHabis(bomb);
                bomb.updateSlide(world);
            }
            cek(bomb.getPosition().x() > 3, "Bomb bergeser ke kanan dari posisi awal x=3");
        } catch (Exception e) {
            cek(false, "Error saat menguji bomb kick: " + e.getMessage());
        }
    }

    private static void paksaCooldownSlideHabis(Bomb bomb) throws Exception {
        Field f = Bomb.class.getDeclaredField("slideCooldown");
        f.setAccessible(true);
        f.setDouble(bomb, 0.0);
    }
}