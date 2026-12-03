# Modul Map & Infra (Kelompok K1-Q)

Cakupan sesuai dokumen pembagian tugas Milestone 1: F00.3, F04, F07.1, F07.2, F07.3.5, B01 (Renderable pada tile), B04 (ControlScheme, hitThisPeriod), B05 (Observer dan Command), serta setup repo, Makefile, konfigurasi map, dan Gradle.

## Isi paket

| Paket | Kelas |
|---|---|
| `model.common` | `Entity`, `Position`, `Direction`, `Updatable`, `Renderable`, `Damageable`, `EntityRegistry<T>`, `OccupancyView`* |
| `model.map` | `Grid<T>`, `GameMap`, `MapSymbol`, `MapLoader`, `MapValidator`, `GameConfig`, `Tile`, `FloorTile`, `ExitTile`, `SwitchTile`, `Gate`, `GateState`, `LaserTrap`, `LaserState`, `EnvironmentMechanism`, `SecuritySystem`, `SecurityListener`, `ReactiveTile`*, `MapDefinition`*, `BlastTrace`*, `BlockDestroyed`* |
| `model.block` | `Block`, `IndestructibleBlock`, `DestructibleBlock` |
| `core.input` | `Command`, `MoveCommand`, `PlaceBombCommand`, `SelectBombCommand`, `DetonateCommand`, `ControlScheme` |
| `exception` | `MapLoadException`, `InvalidMapException` |

\* belum ada di class diagram, perlu ditambahkan (lihat bagian "Perubahan dari rancangan").

`src/test/java/model/map` berisi `MapInfraSelfTest` (24 pengujian) dan `MapPreview` (alat demo).

## Stub sementara

Folder `stubs/` berisi `core.GameWorld`, `core.state.InputAction`, `model.player.Player`, `model.player.BombType`, dan `exception.InvalidActionException`, cukup untuk mengompilasi modul ini sendirian. Makefile dan Gradle mengecek per file: begitu `src/main/java/core/GameWorld.java` (misalnya) ada, stub yang sama otomatis diabaikan. Stub tidak perlu dihapus manual dan jangan dipindah ke `src/`.

Dua hal di stub yang berupa asumsi dan perlu dicocokkan dengan kode asli:

* `Player` dipanggil dengan `move(Direction, GameWorld)`, `placeBomb(GameWorld)`, `selectBomb(BombType)`, `detonateRemote(GameWorld)`. `placeBomb` dan `selectBomb` melempar checked `InvalidActionException` (sesuai diagram); `PlaceBombCommand` dan `SelectBombCommand` menangkapnya dan mengabaikan aksi (cukup dicatat di log level DEBUG). Kalau nama di Player asli beda, cukup ubah satu baris `execute()` di tiap Command.
* `ControlScheme.resolve()` mengembalikan `Optional<core.state.InputAction>` dengan konstanta `MOVE_UP`, `MOVE_DOWN`, `MOVE_LEFT`, `MOVE_RIGHT`, `PLACE_BOMB`, `SELECT_NORMAL`, `SELECT_PUMPED`, `SELECT_REMOTE`, `DETONATE`.

## Cara pakai oleh modul lain

**Core & Flow (Daffa)**

```java
GameConfig config = GameConfig.load(Path.of("config/game.properties"));
GameMap map;
try {
    map = new MapLoader().loadMap(config.getMapPath(), config);
} catch (InvalidMapException e) {
    // F00.3.7: tampilkan e.getViolations(), jangan masuk PLAYING
} catch (MapLoadException e) {
    // file tidak ada / format rusak
}
map.bindOccupancy(gameWorld);          // GameWorld implements OccupancyView
// Bomb & Map loop, tiap tick:
map.update(deltaSeconds);
// Restart (saat loop berhenti):
map.reset();
```

`WorldFactory` membuat entity dari `map.getPlayerSpawn()`, `getEnemySpawns()`, `getBossSpawn()`, dan `getInitialPowerUps()`.

`KeyboardController`:

```java
if (keyCode == ControlScheme.PAUSE_KEY) { /* pause */ return; }
for (ControlScheme s : schemes) {                       // ControlScheme.forPlayers(1 atau 2)
    s.resolve(keyCode).ifPresent(action -> {
        Player p = players.get(s.getPlayerIndex());     // index 0-based
        queue.offer(toCommand(action, p));              // MoveCommand, PlaceBombCommand, ...
    });
}
```

Esc sengaja tidak dipetakan oleh `resolve()`, supaya satu tekanan Esc tidak terbaca dua kali di mode co-op. `PlayerActionLoop` mengambil Command dari `BlockingQueue<Command>` lalu memanggil `command.execute(world)`.

**Player & Bomb (Nathanael)**

* `Player` extends `Entity` dan implements `Damageable` (`boolean takeDamage(int amount)`: kembalikan `false` kalau sedang invulnerable).
* Setelah player pindah petak: `map.onPlayerEnter(newPos)`. Hanya saat pindah, bukan tiap tick, supaya Switch tidak terus mereset timer.
* Cek gerak: `map.isWalkable(pos)` ditambah cek bomb/enemy di GameWorld.
* Pasang bomb: `map.canPlaceBomb(pos)` ditambah cek "belum ada bomb di petak ini".
* Explosion: `BlastTrace t = map.traceBlast(center, range);` lalu untuk tiap `t.blocksHit()` panggil `map.destroyBlockAt(pos, isPumped)`. Kalau hasilnya ada dan `drop()` berisi simbol, spawn Power-Up itu; kalau kosong, jalankan peluang acak 30%.
* Respawn F01.2.4.3: `map.findNearestWalkable(spawn, p -> !world.isOccupied(p))`.

**Enemy & Boss (Agastya)**

* `NormalEnemy`/`BossEnemy` extends `Entity` dan implements `Damageable`.
* Gerak/PathFinder: `map.isWalkable(pos)`; `Grid<Integer>` bisa dipakai untuk peta jarak BFS.
* X-Beam yang berhenti di Block: `map.blocksExplosion(pos)` atau `map.getTile(pos) instanceof Block`.

## Aturan yang diimplementasikan

**Validasi map (F00.3).** `MapValidator` mengumpulkan semua pelanggaran lalu melempar satu `InvalidMapException`. Aturannya: ukuran 14 x 10; tepat 1 P, 5 E, 1 B, 1 X; tepi map berupa `#`; ada `#` dan `D`; tidak ada terrain map lain (R, W, H, I); semua Gate ditulis `G`; ada Switch kalau ada Gate; `@drop` menunjuk `D`; ada Remote Detonator jaminan; dan semua target (Boss, Exit, spawn Enemy, Remote Detonator) bisa dicapai dari spawn Player.

Cek jalur memakai BFS dua tahap. Tahap pertama menganggap Gate sebagai dinding; kalau ada Switch yang tercapai, tahap kedua mengulang BFS dengan Gate bisa dilewati. Block `D` dianggap bisa dilewati karena bisa dihancurkan. Batasannya, validator tidak menghitung apakah 6 detik cukup untuk berjalan dari Switch ke Gate. Di Black Fortress jaraknya 3 petak, jadi aman.

**Explosion vs map (F03.2).** `traceBlast` menyebar ke empat arah. Petak block dan Gate CLOSED menghentikan penyebaran dan tidak termasuk area. Gate OPEN dilewati. Penghancuran block terpisah (`destroyBlockAt`) dan memakai compare-and-set pada grid, jadi kalau dua ledakan mengenai block yang sama bersamaan, hanya satu yang mendapat drop.

**Black Fortress (F07.3.5).** Switch memicu `SecuritySystem.trigger()`. Gate langsung OPEN, Laser INACTIVE. Pada detik ke-5 Laser berstatus WARNING (tampil `!`). Pada detik ke-6 Laser ACTIVE dengan periode baru, dan Gate masuk CLOSING lalu menjadi CLOSED begitu petaknya kosong. Menginjak Switch lagi mengulang hitungan 6 detik dan membatalkan CLOSING. Laser memberi 1 damage per player per periode aktif; player yang sedang invulnerable tidak dicatat sebagai "sudah kena".

**Timer pakai delta time.** Semua mekanisme maju lewat `update(deltaSeconds)` dari Bomb & Map loop, tidak ada thread atau `sleep` sendiri. Pause otomatis membekukan timer Switch: kalau loop berhenti memanggil `update`, waktu berhenti.

## Konsep OOP di modul ini

| Konsep | Di mana | Alasan |
|---|---|---|
| Inheritance | `Tile` → `Block` → `DestructibleBlock`, `Tile` → `Gate`/`LaserTrap`/`SwitchTile` | Perilaku bersama (posisi, simbol) ditulis sekali |
| Abstract class / interface | `Tile`, `Block`, `EnvironmentMechanism`, `SecurityListener`, `Command`, `OccupancyView` | Pemanggil bergantung pada kontrak, bukan kelas konkret |
| Polymorphism | `tile.isWalkable()`, `tile.blocksExplosion()`, `block.isDestroyedBy(pumped)`, `command.execute(world)` | Tidak ada rantai `instanceof`/`switch` di kode pemanggil |
| Generics | `Grid<T>`, `EntityRegistry<T extends Entity>`, `ofType(Class<S>)`, `GameConfig.get(key, parser, fallback)` | Satu wadah dipakai untuk Tile, Boolean (BFS), Enemy, Bomb |
| Collections | `List`, `Map`, `Set`, `EnumSet`, `EnumMap`, `Deque` (BFS) | |
| Exceptions | `MapLoadException` (checked), `InvalidMapException` berisi daftar pelanggaran | F00.3.7 |
| Concurrency | `AtomicReferenceArray` di `Grid`, `CopyOnWriteArrayList` di `EntityRegistry`, `synchronized` di `SecuritySystem`/`Gate`/`LaserTrap`, `ConcurrentHashMap.newKeySet()` untuk `hitThisPeriod` | Diakses thread input, Player Action, Enemy, Bomb & Map, dan render |

**Design pattern.** Observer (`SecuritySystem` → `Gate`, `LaserTrap`), Command (`Command` + 4 implementasi), Builder kecil di `ControlScheme`, Factory method di `GameMap.createTile`.

**SOLID.** SRP: Loader/Validator/GameMap terpisah. OCP: aturan validasi berupa daftar `MapRule`, tile baru cukup subkelas. DIP: Map bergantung ke `OccupancyView` dan `Damageable`, bukan ke Player/GameWorld. ISP: `Renderable`, `Damageable`, `Updatable` dipecah kecil.

## Perubahan dari rancangan Milestone 1 (perlu masuk class diagram)

1. `GateState` mendapat nilai `CLOSING` untuk aturan "Gate menunggu petaknya kosong".
2. `LaserTrap.hitThisPeriod` bertipe `Set<Damageable>`, bukan `Set<Player>`, agar `model.map` tidak bergantung ke `model.player`.
3. Kelas tambahan: `OccupancyView` (diimplementasikan GameWorld), `ReactiveTile` (Gate dan LaserTrap yang dicek tiap tick), `MapDefinition` (hasil parse file, dipakai ulang saat Restart), `BlastTrace` dan `BlockDestroyed` (hasil kueri ledakan untuk modul Bomb).
4. `ControlScheme.getPlayerIndex()` (permintaan Daffa) dan `keyFor(InputAction)` untuk HUD/How to Play.
5. API yang berbeda dari diagram: `Block.isDestroyedBy(boolean pumped)` (pengganti cek jenis block), `Tile.onPlayerEnter()` dan `GameMap.onPlayerEnter(Position)` (pemicu Switch), `Damageable.takeDamage(int)` mengembalikan `boolean` (false kalau invulnerable, dipakai aturan Laser Trap), serta `GameMap.traceBlast(Position, int)` dan `GameMap.destroyBlockAt(Position, boolean)` yang dipakai Explosion.
6. Laser Trap nonaktif tampil `.` di CLI karena legenda tidak punya simbolnya; GUI memakai sprite `laser_inactive`.
7. Remote Detonator jaminan (F06.3.9) ditaruh lewat `@drop 2 5 r` pada Destructible Block baris 2 kolom 5.

## Menjalankan

Makefile memakai `find`, jadi di Windows jalankan lewat Git Bash atau WSL. Tanpa keduanya, pakai `gradlew.bat`.

```
make test       # self-test modul Map & Infra
make preview    # validasi map + simulasi siklus Switch
make build      # kompilasi
./gradlew selfTest
```
