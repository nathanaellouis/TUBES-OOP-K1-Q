# Nangor Blast

**Tugas Besar IF2010 Pemrograman Berorientasi Objek**

| | |
|---|---|
| **Mata Kuliah** | IF2010 Pemrograman Berorientasi Objek |
| **Kelas** | K-01 |
| **Kelompok** | Q |
| **Map** | Type E: Black Fortress |

### Anggota Kelompok

| NIM | Nama |
|---|---|
| 18225015 | Nathanael Louis Cahyono |
| 18225093 | Agastya Tristan Dhaniswara |
| 18225043 | Muhammad Daffa Aprilianto |
| 18225037 | Ragawa Bhramastya Aquila Saksono |

---

## Deskripsi Program

Nangor Blast adalah permainan bergaya Bomberman yang dibuat dengan bahasa Java. Pemain mengendalikan Deeper untuk menjelajahi Black Fortress, menghancurkan penghalang dengan bomb, mengalahkan 5 Normal Enemy serta dua boss (Cerberus, lalu Altair), dan mencapai pintu keluar sebelum waktu 300 detik habis.

Program menggunakan antarmuka grafis (GUI) berbasis Java Swing dengan arsitektur MVC. Proses permainan (input pemain, pergerakan enemy, bomb, mekanisme map, dan timer) berjalan secara konkuren di thread terpisah.

## Kebutuhan Sistem

- Java Development Kit (JDK) 17 atau lebih baru
- Gradle (sudah disertakan melalui Gradle Wrapper `gradlew`, tidak perlu instalasi terpisah)
- GNU Make
- Sistem operasi Windows, Linux, atau macOS dengan dukungan tampilan grafis

## Struktur Repository

```
.
├── src/            # Kode program Java
│   ├── main/java/  # Source code (core, model, view, controller)
│   └── test/java/  # Unit test & integration test
├── config/         # File konfigurasi dan data map (mis. black_fortress.txt, game.properties)
├── assets/         # Sprite GUI <key>.png (aset tim 64x64, diperkecil otomatis ke tile 48 px saat dimuat)
│   ├── audio/      # Musik dan efek suara (.wav), kredit di CREDITS.txt
│   └── fonts/      # Font Cinzel dan EB Garamond (lisensi OFL)
├── doc/            # Class diagram & pembagian tugas (PDF), MAP_INFRA.md, spesifikasi/
├── Makefile        # Otomatisasi build, run, test, dan clean
└── README.md
```

## Cara Kompilasi dan Menjalankan Program

Jalankan perintah berikut dari root repository.

| Perintah | Fungsi |
|---|---|
| `make build` | Melakukan kompilasi ke `build/make/classes` (javac, tanpa internet) |
| `make run` | Menjalankan program |
| `make preview` | Memvalidasi dan menampilkan map, lalu menyimulasikan Switch (`MAP=path` opsional) |
| `make test` | Menjalankan self-test Map & Infra, Player & Bomb, dan Enemy & Boss |
| `make sprites` | Membuat sprite pengganti di `assets/` (file yang sudah ada tidak ditimpa) |
| `make clean` | Menghapus hasil build |

Contoh:

```bash
make build
make run
```

Tanpa Make, program juga dapat dijalankan langsung dengan Gradle Wrapper:

```bash
./gradlew build      # Windows: gradlew.bat build
./gradlew run        # Windows: gradlew.bat run
```

## Cara Bermain

Tujuan permainan: kalahkan seluruh Normal Enemy, Cerberus, dan Altair, kemudian capai pintu keluar (X) sebelum timer habis. Permainan kalah apabila nyawa habis atau timer mencapai 0.

### Kontrol

| Aksi | Player 1 | Player 2 (mode Local Co-op) |
|---|---|---|
| Bergerak | W / A / S / D | ↑ / ← / ↓ / → |
| Pasang bomb | B | L |
| Pilih Normal Bomb | F | I |
| Pilih Pumped Bomb | E | K |
| Pilih Remote Bomb (setelah mendapat Remote Detonator) | R | J |
| Detonasi Remote Bomb | Q | H |
| Tendang bomb (Bomb Kick) | Berjalan ke arah bomb | Berjalan ke arah bomb |
| Pause | Esc | Esc |

Normal Bomb dipilih secara default ketika permainan dimulai. Jenis bomb yang sedang dipilih ditampilkan di HUD.

### Testing Mode

Pilihan **Testing Mode** di menu utama memulai permainan 1 pemain dengan waktu yang tidak dibatasi (HUD menampilkan `TESTING` di tempat timer) dan 10 nyawa. Mode ini disediakan untuk mencoba boss dan mekanik lain tanpa tekanan waktu; aturan permainan lainnya tetap sama.

## Pembagian Tugas

| Anggota | Peran | Tugas | Konsep OOP | Design Pattern | Koordinator |
|---|---|---|---|---|---|
| Muhammad Daffa Aprilianto | Core, Flow & UI | F00.1, F00.2, F00.4 Inisialisasi & Restart, F08 Score, F09 Menu, Game Loop, Pause, Win/Lose, UI/Display Manager (GUI) | Concurrency, Exceptions | State | Integration Test |
| Nathanael Louis Cahyono | Player, Bomb & Power-Up | F01 Player, F02 Bomb (Normal, Pumped, Remote), F03 Explosion, F06 Power-Up | Inheritance, Polymorphism | Factory | Class Diagram |
| Agastya Tristan Dhaniswara | Enemy & Boss | F05.1–F05.2 Enemy Patrol/Chase, F05.3.1 Aturan Umum Boss, F05.3.6 Cerberus & Altair | Abstract Class, Polymorphism | Strategy | Log Activity |
| Ragawa Bhramastya Aquila Saksono | Map, Input & Infra | F00.3 Validasi Map, F04 Block, F07.1–F07.2 Aturan & Legenda Map, F07.3.5 Switch, Gate, Laser Trap, paket model.common, setup repository, Gradle, Makefile, config | Generics, Collections | Observer, Command | Buklet & README |

**Tugas bonus:**

| Bonus | Penanggung Jawab |
|---|---|
| B01 GUI | Muhammad Daffa Aprilianto (View & Controller); seluruh anggota (visual entitas di modul masing-masing) |
| B02 Bomb Kick | Nathanael Louis Cahyono |
| B04 Local Multiplayer | Seluruh anggota: mode, HUD & win/lose co-op (Daffa); status per pemain & friendly fire (Nathanael); target enemy/boss (Agastya); kontrol 2 pemain & LaserTrap (Ragawa) |
| B05 Design Pattern | State (Daffa), Factory (Nathanael), Strategy (Agastya), Observer & Command (Ragawa) |

Class diagram, buklet, log activity, dan testing dikerjakan bersama.

## Daftar Fitur dan Status Pengerjaan

### Fitur Wajib

| Kode | Fitur | Status |
|---|---|---|
| F00 | Inisialisasi Permainan, Validasi Map, Restart | Selesai |
| F01 | Player | Selesai |
| F02 | Bomb (Normal, Pumped, Remote) | Selesai |
| F03 | Explosion | Selesai |
| F04 | Block (Indestructible, Destructible) | Selesai |
| F05 | Enemy (Patrol, Chase) & Boss (Cerberus, Altair) | Selesai |
| F06 | Power-Up | Selesai |
| F07 | Map Black Fortress (Switch, Gate, Laser Trap) | Selesai |
| F08 | Score | Selesai |
| F09 | Game Flow (Menu, Game State, Game Process, Game Over, Pause) | Selesai |

### Fitur Bonus

| Kode | Fitur | Status |
|---|---|---|
| B01 | GUI (Java Swing, MVC) | Selesai |
| B02 | Bomb Kick | Selesai |
| B04 | Local Multiplayer (Co-op) | Selesai |
| B05 | Design Pattern (State, Factory, Strategy, Observer, Command) | Selesai |

## Penerapan Konsep OOP

| Konsep | Penerapan |
|---|---|
| Inheritance | `Player`, `Bomb`, `Enemy`, `Block`, `PowerUp`, `Explosion` diturunkan dari `Entity`; jenis bomb, power-up, block, tile, dan boss diturunkan dari kelas induknya |
| Abstract Class / Interface | `Entity`, `Enemy`, `BossEnemy`, `Bomb`, `Tile`, `GameState`, `GameLoop`; interface `Damageable`, `Updatable`, `AttackPattern`, `MovementStrategy`, `Command` |
| Polymorphism | `update()`, `onExplosionHit()`, `getBossDamage()`, `applyTo()`, `execute()` berperilaku berbeda di tiap subclass |
| Generics | `EntityRegistry<T extends Entity>`, `Grid<T>` |
| Exceptions | `MapLoadException`, `InvalidMapException`, `InvalidActionException`, `InvalidInputException` |
| Collections | `List`, `Set`, `Map`, `Queue`, `BlockingQueue` untuk daftar entitas, target serangan, pemetaan tombol, dan urutan boss |
| Concurrency | `ScheduledExecutorService` untuk loop player, enemy, bomb & map, dan timer; `BlockingQueue` untuk input; `ReentrantReadWriteLock` untuk data game bersama |

## Design Pattern

| Pattern | Penerapan |
|---|---|
| State | Pergantian kondisi game: Menu, Playing, Paused, Win, Lose |
| Factory | `BombFactory` dan `PowerUpFactory` untuk pembuatan bomb dan power-up |
| Strategy | `MovementStrategy` (patrol/chase) dan `AttackPattern` (pola serangan boss) |
| Observer | `SecuritySystem` memberi tahu seluruh Gate dan Laser Trap saat Switch diaktifkan |
| Command | Aksi pemain dibungkus sebagai objek `Command` dan diantrikan agar input dua pemain dapat diproses dengan aman |
