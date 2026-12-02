# Nangor Blast

Permainan Bomberman berbasis CLI yang dibuat dengan Java untuk Tugas Besar IF2010 Pemrograman Berorientasi Objek 2026. Pemain mengendalikan Deeper untuk mengalahkan seluruh Normal Enemy dan Boss Draco di **Map A: Green Garden**, lalu mencapai pintu keluar sebelum waktu 300 detik habis.

**Kelompok:** M

| Nama | NIM |
| --- | --- |
| Dylan Moreno | 18225048 |
| Dhean Zhafirkhalis Mudtiza | 18225092 |
| Muhammad Daffa Al Ghifari | 18223016 |
| Alexander Stefan Wijaya | 18225072 |

## Kebutuhan

- **JDK 21 sampai 26** (cek dengan `java -version`)
- **make** (Mac/Linux sudah ada; Windows lewat Git Bash atau WSL)
- Koneksi internet saat build pertama, untuk mengunduh Gradle dan library

Gradle tidak perlu di-install karena repo ini memakai Gradle Wrapper (`gradlew`).

## Cara compile dan menjalankan

Dengan Makefile:

```bash
make build   # compile program
make run     # compile lalu jalankan game
make test    # jalankan unit test
make clean   # hapus hasil build dan log
```

Tanpa make (Windows CMD/PowerShell):

```bat
gradlew.bat installDist
build\install\nangor-blast\bin\nangor-blast.bat
```

Log program tersimpan di `logs/game.log`.

## Struktur folder

```
src/     kode program Java (src/main/java) dan unit test (src/test/java)
config/  file konfigurasi dan contoh data, mis. map Green Garden
doc/     dokumen PDF: pembagian tugas, class diagram, buklet, log activity
```

Package di `src/main/java/nangorblast`:

| Package | Isi | PIC |
| --- | --- | --- |
| `model` | Kontrak bersama: Position, Direction, Entity, GameWorld, dst. | Dylan |
| `core`, `input`, `ui` | Game engine, game loop, input, tampilan CLI dan GUI | Dylan |
| `player`, `bomb`, `explosion` | Player, Bomb, Explosion | Dhean |
| `enemy`, `boss` | Normal Enemy, Boss Draco | Daghif |
| `map`, `block`, `powerup` | Map, Block, Power-Up, Score | Tepan |

## Pembagian tugas

| Anggota | Fitur wajib | Bonus |
| --- | --- | --- |
| Dylan | Setup repo, kontrak bersama, F00 Inisialisasi & Restart, F09 Game Flow (menu, game loop, state, pause, game over), rilis | B01 GUI, B04 input dan aturan co-op |
| Dhean | F01 Player, F02 Bomb, F03 Explosion | B02 Bomb Kick, B04 player kedua |
| Daghif | Pathfinder, F05 Enemy (Patrol, Chase, Boss Draco) | BXX Kreativitas |
| Tepan | F04 Block, F06 Power-Up, F07 Map, F00.3 Validasi Map, F08 Score | B03 Map Maker |
| Semua | | B05 Design Pattern |

## Daftar fitur dan status

| Kode | Fitur | PIC | Status |
| --- | --- | --- | --- |
| F00 | Inisialisasi Permainan & Restart | Dylan | Fondasi sesi tersedia; integrasi modul belum |
| F00.3 | Validasi Map | Tepan | Belum |
| F01 | Player | Dhean | Belum |
| F02 | Bomb (Normal, Pumped, Remote) | Dhean | Belum |
| F03 | Explosion | Dhean | Belum |
| F04 | Block (Indestructible, Destructible, Reinforced) | Tepan | Belum |
| F05 | Enemy (Patrol, Chase) & Boss Draco | Daghif | Belum |
| F06 | Power-Up | Tepan | Belum |
| F07 | Map Green Garden | Tepan | Belum |
| F08 | Score | Tepan | Belum |
| F09 | Game Flow (menu, state, game process, game over, pause) | Dylan | Engine dan input tersedia; menu dan render belum |
| B01 | GUI | Dylan | Belum |
| B02 | Bomb Kick | Dhean | Belum |
| B03 | Map Maker | Tepan | Belum |
| B04 | Local Multiplayer | Dylan, Dhean | Belum |
| B05 | Design Pattern | Semua | Belum |
| BXX | Kreativitas | Daghif | Belum |

Rincian bagian Dylan, pengujian, dan dependensi integrasi tercatat pada
[progres implementasi](doc/progres-dylan.md). Entry point masih menampilkan pesan
awal; status fondasi di atas belum berarti game dapat dimainkan secara lengkap.
