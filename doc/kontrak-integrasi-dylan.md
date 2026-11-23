# Usulan kontrak integrasi Dylan

Status: **usulan untuk review kelompok**, belum menjadi API yang disepakati.
Baseline: `main` pada commit `d3c7b72`. Acuan: spesifikasi v1.2,
`Class Diagram.pdf`, dan `IF2010_M_Milestone1.pdf` di folder ini.
PR ini hanya mengubah dokumentasi; seluruh signature di bawah merupakan usulan.

## Tujuan dan pembagian tanggung jawab

Kontrak ini memungkinkan F00 dan F09 diimplementasikan tanpa Dylan mengambil
alih logika gameplay anggota lain. Fitur wajib Green Garden diselesaikan dahulu,
kemudian GUI dan co-op. Aturan gameplay tetap mengikuti spesifikasi.

| Pemilik | Implementasi yang disediakan |
| --- | --- |
| Dylan | Kontrak bersama, dunia game, engine/loop, timer, input/command, menu, CLI/GUI, aturan sesi single-player/co-op |
| Dhean | Player, bomb, explosion, damage/respawn player, aksi dan status masing-masing pemain |
| Daghif | Enemy, Draco, pola serangan, pathfinding, notifikasi enemy dikalahkan |
| Tepan | Map/grid, loader, validator, block, power-up/drop, factory entitas, score |

Tidak ada perubahan interface bersama sebelum Dylan, Dhean, Daghif, dan Tepan
menyetujui usulan ini. Persetujuan dicatat pada PR; merge saja tidak dianggap
sebagai bukti persetujuan seluruh anggota. Perbedaan yang disepakati diperbarui
di dokumen ini sebelum implementasi kontrak.

## Selisih kode dengan rancangan

| Kontrak saat ini | Kebutuhan integrasi dan usulan |
| --- | --- |
| `Updatable` terpisah; `Entity` belum mengimplementasikannya | Entitas dinamis mengimplementasikan `Updatable`; loop hanya memperbarui entitas aktif yang mendukung kontrak ini. Tidak mewajibkan power-up pasif memiliki update kosong. |
| `GameWorld` belum menyediakan akses score, penambahan power-up, atau callback block hancur | Tambahkan `int getScore()`, `void addPowerUp(PowerUp powerUp)`, dan `void onBlockDestroyed(Block block)`. Dua metode pertama mengikuti diagram; callback ditambahkan ke interface agar Explosion tidak bergantung pada kelas implementasi world. Semua signature lama dipertahankan. |
| `MapGrid` belum menyediakan mutasi block atau area boss | Tambahkan `void removeBlock(Position position)` dan `Set<Position> bossArea()`. Area boss ditentukan modul map, bukan ditebak engine. |
| `Damageable` hanya memiliki `takeDamage` | Tambahkan `boolean isAlive()` sesuai class diagram. Implementasi player/enemy menjadi tanggung jawab pemiliknya. |
| Player/bomb/enemy masih berupa kerangka | Pemilik menyediakan aksi dan pembacaan status pada bagian berikut sebelum integrasi produksi. |
| `Renderer.render(GameWorld)` hanya menerima model yang bisa berubah | Ganti menjadi `void render(GameSnapshot snapshot)` secara terkoordinasi sebelum renderer konkret dibuat. Snapshot mencakup HUD dan kondisi serangan, tanpa referensi entitas mutable. |
| `AttackPattern` sudah berupa interface | Pertahankan `canUse`, `targetTiles`, `durationSeconds`, dan `makesVulnerable` yang ada. Tidak menggantinya dengan abstract class atau nama metode berbeda hanya untuk menyamai diagram. |

`GameSnapshot` diusulkan sebagai record pada package `model`: `int width`,
`int height`, `List<String> rows`, `List<PlayerStatus> players`, `int score`,
`int secondsLeft`, dan `GameState state`. Setiap karakter baris mewakili satu tile.
`PlayerStatus` adalah record berisi `int playerIndex`, `int lives`,
`BombType selectedBomb`, `int activeBombs`, `int bombCapacity`, `int blastRange`,
`double speedMultiplier`, dan `boolean remoteUnlocked`. Record dan koleksinya
immutable; `rows` sudah memuat representasi block, power-up, entitas, warning,
dan serangan aktif. CLI/GUI tidak menghitung ulang aturan game.

## API yang dibutuhkan dari modul anggota

Nama mengikuti class diagram kecuali dinyatakan berbeda di atas. Metode tanpa
nilai balik di tabel ini memakai `void`; semua waktu menggunakan detik.

| Pemilik | API yang disediakan dan perilakunya |
| --- | --- |
| Dhean | `Player(int index, Position spawn)`; pertahankan `Player(Position spawn)` untuk kompatibilitas single-player dengan index 0. Index pemain kedua adalah 1. |
| Dhean | `move(Direction, GameWorld)`, `placeBomb(GameWorld): Bomb`, `selectBombType(BombType)`, `detonateRemoteBombs(GameWorld)`, `respawn(GameWorld)`, dan `update(double, GameWorld)`. Command mendelegasikan aksi tanpa menduplikasi collision atau aturan bomb. |
| Dhean | Getter `getPlayerIndex`, `getLives`, `getSelectedBomb`, `getActiveBombs`, `getBombCapacity`, `getBlastRange`, `getSpeedMultiplier`, dan `isRemoteUnlocked`; `isAlive()` berasal dari `Damageable`. Dipakai untuk HUD dan game over. |
| Dhean | Player dan bomb mengimplementasikan `Updatable`; explosion juga mengimplementasikan `Updatable` dan menyediakan `Set<Position> getTiles()`. `placeBomb` mendaftarkan bomb melalui `world.addBomb` tepat sekali, lalu mengembalikannya; command tidak mendaftarkannya lagi. |
| Dhean | `BombPlacementException` adalah checked exception untuk pemasangan yang ditolak. Jenis remote yang belum terbuka diabaikan oleh `selectBombType`, tanpa mengganti pilihan sebelumnya. |
| Daghif | Enemy mengimplementasikan `Damageable` dan `Updatable`, serta `int getScoreValue()` dan `addObserver(EnemyObserver)`. Notifikasi `onEnemyDefeated(Enemy)` dikirim tepat sekali saat enemy beralih menjadi kalah. |
| Daghif | Boss menyediakan `Set<Position> getWarningTiles()`, `Set<Position> getActiveTiles()`, dan `boolean isVulnerable()`. Target serangan dikunci saat warning dimulai. |
| Tepan | `MapLoader.load(String): GameMap`, `MapValidator.validate(GameMap)`, serta checked `InvalidMapException`. Kegagalan baca/parse dipresentasikan sebagai `InvalidMapException` dengan penyebab aslinya. Engine tidak membuka sesi PLAYING sebelum validasi selesai. |
| Tepan | `GameMap` mengimplementasikan `MapGrid`; `EntityFactory.createEnemy(char, Position, MapGrid): Enemy` membuat normal enemy atau Draco sesuai simbol/spawn. Factory menentukan strategi enemy, bukan engine. |
| Tepan | `Block.symbol(): char` dan `PowerUp.applyTo(Player)` melengkapi kontrak yang ada. `PowerUpSpawner.rollDrop(): Optional<PowerUpType>` dan `assignGuaranteedRemote(List<DestructibleBlock>)` memastikan drop acak serta remote yang dijamin sesuai F06. |
| Tepan | `ScoreManager.add(int)`, `int getScore()`, `reset()`, `applyWinBonus(int lives, int secondsLeft)`, dan implementasi `EnemyObserver`. Nilai bonus mengikuti F08. |

`Grid<T>`, `Tile`, dan detail algoritma validator/pathfinder mengikuti kesepakatan
Tepan dan Daghif. Dylan memakai `MapGrid`, hasil validasi, dan factory; tidak
membuat loader, validator, pathfinder, atau layanan score tandingan.

## Alur data dan kepemilikan perubahan state

1. Engine memuat dan memvalidasi map baru, menginisialisasi drop yang dijamin,
   kemudian membentuk sesi baru dengan player, lima normal enemy, dan Draco.
   Observer score didaftarkan sebelum update pertama. Bomb/explosion kosong,
   score nol, timer 300 detik, dan state baru menjadi PLAYING setelah seluruh
   proses berhasil. Map tidak valid kembali ke menu dengan pesan yang jelas.
2. Input menghasilkan `Command` melalui `BlockingQueue`. Player loop mengambil
   command dan memanggil API player. Input tidak mengubah entitas langsung.
3. Input, player, enemy, bomb/map, dan render dijadwalkan dengan
   `ScheduledExecutorService`. Mutasi dunia, score, timer, state sesi, serta
   pemeriksaan game over berjalan di bawah satu `ReentrantLock`. Game over
   diperiksa setelah siklus simulasi lengkap, bukan di tengah update entitas.
4. Daftar dari `GameWorld` merupakan salinan yang tidak dapat diubah strukturnya;
   elemennya tetap entitas mutable yang hanya boleh diakses dalam lock dunia.
   Penambahan bomb/explosion/power-up memakai metode world. Update memakai
   salinan daftar agar chain explosion tidak merusak iterasi yang sedang berjalan.
   Entitas nonaktif dibersihkan setelah pembaruan.
5. `isFree` memeriksa batas, block, bomb aktif, dan entitas penghalang, dengan
   mengabaikan `mover` sendiri. Pengecualian meninggalkan bomb baru dipasang
   ditangani Player. Kontak enemy dengan player tetap harus memicu damage melalui
   pemeriksaan tile tujuan tanpa memerlukan perpindahan ke tile yang terhalang.
6. Explosion memanggil `Block.hitBy` sekali untuk block yang terkena. Jika hancur,
   `world.onBlockDestroyed(Block)` menghapusnya dari map dan
   meneruskan drop ke spawner Tepan. Tile block tidak masuk area ledakan dan
   penyebaran berhenti pada block tersebut, termasuk pada tick penghancurannya.
7. Score kekalahan enemy hanya melalui observer; `addScore` tidak dipanggil lagi
   untuk kejadian yang sama. Engine memanggil bonus sekali ketika transisi WIN,
   dengan jumlah nyawa pemain yang masih aktif dan detik tersisa yang ditampilkan.
8. Snapshot dibuat di bawah lock; render dan operasi terminal/Swing dilakukan
   setelah lock dilepas. Tidak menunggu event Swing atau keyboard sambil memegang
   lock. Warning menggunakan `!`; area serangan aktif menggunakan `*`.
9. Pause membekukan timer, fuse, cooldown, dan update gameplay. Input sistem tetap
   menerima resume/restart/menu; command gameplay selama pause dibuang. Resume
   mengatur ulang acuan delta-time. Restart membuat sesi baru, membersihkan queue,
   dan memastikan callback sesi lama tidak bisa mengubah sesi baru.
10. Menu/exit menutup sumber input, renderer, dan executor lama sebelum membuat
    penggantinya. GUI dan co-op baru diintegrasikan setelah fitur wajib lolos.

## Urutan implementasi dan review

Setelah kontrak disetujui, perubahan API bersama dan implementasi dunia game
masuk PR `codex/dylan-game-world`. Perubahan signature pada kelas milik anggota
lain dikoordinasikan dalam PR itu; implementasi gameplay tetap oleh PIC masing-masing.
Tahap selanjutnya: F00, loop F09, keyboard, CLI, game flow lengkap, GUI, co-op,
lalu dokumentasi integrasi. Setiap fitur memakai branch dan PR terpisah dari
`main` terbaru; tidak merge otomatis atau melanjutkan fitur yang menunggu review.

Engine diuji dengan test double untuk modul yang belum tersedia. Test double
hanya berada di source test. PR tidak mengklaim gameplay sudah dapat dimainkan
sebelum loader, validator, player, enemy, dan score produksi diintegrasikan.

Checklist review kontrak (belum disetujui):

- [ ] Dylan: lifecycle, locking, snapshot, dan command queue.
- [ ] Dhean: aksi player, kepemilikan pendaftaran bomb, status HUD, dan update.
- [ ] Daghif: update enemy, kontak, warning, dan notifikasi score tepat sekali.
- [ ] Tepan: loader/validator/factory, mutasi block/drop, area boss, dan score.

## Pemeriksaan pada PR implementasi

- Setiap PR: `gradlew.bat test` dan `gradlew.bat installDist` berhasil.
- Kontrak: fake implementasi seluruh interface dapat dikompilasi; signature
  yang dipertahankan tetap dapat dipakai pemanggil lama.
- Sesi: map gagal tidak membuka PLAYING; restart mengembalikan seluruh nilai awal.
- Waktu/concurrency: pause tidak mengurangi waktu; resume tidak melonjak;
  update dan chain explosion tidak menyebabkan mutasi koleksi saat iterasi.
- Integrasi: bomb/drop/score hanya didaftarkan sekali; tidak ada loop atau input
  sesi lama yang tetap berjalan setelah restart/menu/exit.
- Game over wajib: semua enemy dan boss kalah serta player mencapai exit untuk
  WIN; nyawa habis atau waktu nol untuk LOSE; bonus hanya sekali pada WIN.
- Co-op: index dan kontrol terpisah, timer/score bersama, LOSE saat semua pemain
  mati atau waktu nol; WIN mengikuti B04 ketika semua boss kalah dan pemain
  yang masih aktif mencapai exit.

Kode implementasi memakai nama yang jelas dan komentar bahasa Indonesia pada
aturan spesifikasi, alasan desain, serta batas lock. Tidak menambah abstraksi
yang hanya diperlukan oleh fitur yang belum dikerjakan.
