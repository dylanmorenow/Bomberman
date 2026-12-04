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
- **make** jika memakai Makefile (di Windows bisa memakai Git Bash atau WSL)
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

Jalankan dari terminal interaktif. Ukuran 66 × 20 menampilkan semua petunjuk.
Pilih **1** untuk mulai,
**2** untuk petunjuk, atau **3** untuk keluar. Gunakan `--map FILE` untuk
menguji layout Green Garden lain. Map dimuat dan divalidasi ketika memilih Start Game.

| Tombol | Aksi |
| --- | --- |
| W, A, S, D | Bergerak |
| Spasi | Pasang bom yang dipilih |
| 1, 2, 3 | Pilih Normal, Pumped, atau Remote |
| Q | Ledakkan semua Remote Bomb milik pemain |
| Esc | Jeda atau lanjutkan permainan |
| R, M | Ulangi sesi atau kembali ke menu |

Ambil `r` untuk membuka Remote Bomb. Pumped Bomb menghancurkan Reinforced Block
(`R`) dan memberi dua damage ke Draco selama fase rentan setelah Fire Breath atau
Swoop. Pintu keluar terbuka setelah kelima Normal Enemy dan Draco dikalahkan.

Tambahkan `--gui` untuk membuka arena 3D dengan model Green Garden dan kontrol
yang sama. Klik kartu bom di bawah arena atau gunakan tombol angka. Kartu aktif
dan bom yang dibawa Deeper menunjukkan pilihan saat ini. Ikon gembok menandai
Remote sampai power-up diambil. Mode ini membutuhkan desktop dengan dukungan OpenGL.
Lobi dan arena memiliki musik jungle yang berbeda. Langkah, penempatan dan
ledakan bom, power-up, serta setiap serangan Draco punya efek suara. Tekan
**F2** atau klik tombol Audio di menu awal atau menu jeda untuk membisukan suara.
Draco melayang dan bertanda **Kebal** saat terlindung. Saat ia mendarat, cari
label **Rentan** dan lingkar hijau. Hitung mundur di panel Draco menunjukkan
berapa lama ledakan masih bisa melukainya.

```bat
build\install\nangor-blast\bin\nangor-blast.bat --gui
```

Tambahkan `--coop` untuk dua pemain di satu keyboard, di CLI atau GUI. P2 memakai
panah untuk gerak, Enter untuk memasang bom, 7/8/9 untuk memilih jenis, dan 0
untuk detonasi. Nyawa, kapasitas, dan power-up berlaku per pemain. Tim berbagi
skor dan waktu. Di GUI, P1 berwarna emas dan P2 biru, dengan label di atas
avatar serta pilihan bom masing-masing. Setelah Draco kalah, satu pemain yang masih hidup harus mencapai
pintu keluar. Ledakan bisa mengenai kedua pemain.

Gunakan `--edit FILE` untuk membuka Map Maker dari terminal. Jika file belum
ada, editor mulai dari layout Green Garden. Ubah block, spawn, exit, dan
power-up dengan tombol yang tampil di layar. Tekan **V** untuk mengecek layout
dan **Enter** untuk menyimpannya. Jalankan ulang dengan `--map FILE` untuk bermain.

Pakai `--practice` untuk latihan Draco. Sesi solo dimulai di arena Draco dengan
Pumped Bomb terpilih dan Remote Bomb sudah terbuka. HUD menampilkan nama serangan
dan hitung mundur saat Draco rentan. Tekan **R** untuk mengulang dari arena.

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
| F00 | Inisialisasi Permainan & Restart | Dylan | Sesi baru memuat ulang map, entitas, timer dan skor |
| F00.3 | Validasi Map | Tepan | Ukuran, jumlah spawn, penempatan dan akses melalui block yang bisa dihancurkan |
| F01 | Player | Dhean | Gerak, collision, damage, respawn dan invulnerability |
| F02 | Bomb (Normal, Pumped, Remote) | Dhean | Tiga tipe bom, fuse, kapasitas dan detonate |
| F03 | Explosion | Dhean | Area silang, damage, durasi 0,5 detik dan ledakan berantai |
| F04 | Block (Indestructible, Destructible, Reinforced) | Tepan | Tiga block dengan aturan ledakan berbeda |
| F05 | Enemy (Patrol, Chase) & Boss Draco | Daghif | Lima Normal Enemy dan dua fase Draco |
| F06 | Power-Up | Tepan | Lima tipe, drop 30% dan Remote Detonator yang dijamin tersedia |
| F07 | Map Green Garden | Tepan | Layout 14 × 10 sesuai spesifikasi |
| F08 | Score | Tepan | Skor kill, bonus kemenangan sekali, dan skor akhir |
| F09 | Game Flow (menu, state, game process, game over, pause) | Dylan | CLI Lanterna dan worker simulasi |
| B01 | GUI | Dylan | Arena 3D jMonkeyEngine, model GLB dan HUD |
| B02 | Bomb Kick | Dhean | Bergerak ke arah bom untuk menendangnya |
| B03 | Map Maker | Tepan | Editor terminal, validasi, simpan dan muat map |
| B04 | Local Multiplayer | Dylan, Dhean | Co-op dua pemain di CLI dan GUI |
| B05 | Design Pattern | Semua | Command, Strategy, Factory, dan Observer |
| BXX | Kreativitas | Daghif | Latihan Draco dengan telegraph dan hitung mundur |

Simulasi berjalan pada satu worker. Input keyboard mengantre Command dan renderer
membaca snapshot yang diambil setelah simulasi melepas lock dunia. Dokumentasi
perencanaan dan aset ada di [folder doc](doc/README.md).

## Dokumen Milestone 2

- [Buklet Nangor Blast](doc/K02_M_Buklet.pdf) memuat panduan main, struktur kelas, pola desain, dan riwayat pengembangan.
- [Log aktivitas Kelompok M](doc/K02_M_Log_Aktivitas.pdf) mencatat kegiatan tiap anggota beserta commit dan pull request yang bisa ditelusuri.
