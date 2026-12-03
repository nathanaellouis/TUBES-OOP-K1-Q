# stubs/

Kelas pengganti sementara supaya branch `feat/map-infra` bisa di-compile sendiri
sebelum branch anggota lain di-merge.

Aturannya per file: `stubs/x/Y.java` hanya dipakai kalau `src/main/java/x/Y.java`
belum ada. Begitu kelas aslinya masuk `main`, stub-nya otomatis diabaikan oleh
Makefile dan Gradle. Folder ini boleh dihapus setelah semua branch di-merge.

| Stub | Pemilik kelas asli |
|---|---|
| core/GameWorld | Daffa |
| core/state/InputAction | Daffa |
| exception/GameException | Daffa |
| model/player/Player, BombType | Nathanael |
| exception/InvalidActionException | Nathanael |
