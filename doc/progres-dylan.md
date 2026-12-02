# Progres implementasi Dylan

Catatan historis dari sebelum integrasi gameplay. Lihat [buklet Milestone 2](Buklet-Nangor-Blast.pdf)
untuk alur pengguna dan struktur kelas setelah integrasi.

Seluruh PR kode dibuat bertingkat dan belum di-merge. PR kontrak #4 tetap
merupakan usulan, bukan persetujuan kelompok. Implementasi di bawah memakai
interface bersama yang ada; penambahan API pada interface menunggu kesepakatan.

## Dunia game

`GameWorldImplementation` menyimpan entitas per sesi, memeriksa tile yang dapat
dimasuki, serta membersihkan entitas nonaktif. `EntityRegistry<T>` mengembalikan
salinan daftar yang tidak bisa diubah strukturnya. Daftar ini masih berisi objek
mutable: pembacaan/mutasi beberapa nilai entitas harus di dalam `withLock` atau
`readLocked`. Referensi map juga mengikuti aturan lock yang sama.

Score diteruskan melalui `IntConsumer` ke layanan score milik Tepan; dunia game
tidak menyimpan score kedua. `addPowerUp` tersedia pada implementasi konkret,
tetapi belum ditambahkan ke interface `GameWorld`. Callback block hancur dan
snapshot renderer belum diintegrasikan karena masih bagian usulan kontrak.

Tes menggunakan map sederhana di source test, bukan loader produksi. Sudah
dicakup: batas map/block, collision pemain/bomb, pengecualian mover sendiri,
entitas nonaktif, salinan koleksi, delegasi score, dan mutasi dari beberapa thread.

Jalankan `gradlew.bat test installDist` untuk pemeriksaan seluruh branch.

## Inisialisasi dan restart sesi (F00)

`GameEngine` menerima `SessionFactory`. Factory produksi nantinya memanggil loader,
validator, factory entitas, dan reset score dari modul pemiliknya. Factory harus
membuat sesi/world baru setiap kali; tidak boleh membuat thread sendiri. Kegagalan
map dibungkus sebagai `GameInitializationException` dengan penyebab aslinya.
`GameSession` menyediakan akses world, total nyawa aktif, status pemain pada exit,
dan callback bonus menang untuk integrasi F09 tanpa mengubah kelas player/enemy.

`start` hanya dari MENU. `restart` membuang sesi lama dan meminta sesi baru,
termasuk ketika LOSE/WIN; jika factory gagal, engine kembali ke MENU dan dapat
dicoba lagi. Timer selalu dimulai dari 300 detik, menerima delta-time berhingga
yang tidak negatif, dan tidak pernah turun di bawah nol. `close` dapat dipanggil
berulang, tetapi engine yang sudah ditutup tidak dapat dimulai lagi.

PR ini menyediakan lifecycle F00; belum memasang factory produksi pada `Main`.
Validasi ukuran/jalur map, reset atribut player, dan reset score masih harus
dipenuhi factory anggota terkait. Tes membuktikan pergantian world, penanganan
kegagalan/retry, timer pecahan detik, dan lifecycle menu/close.

## Simulasi dan state permainan (F09)

Setelah `start`, panggil `startLoop` untuk menjalankan worker `game-simulation`.
Satu siklus mengonsumsi command, memperbarui player/enemy/bomb/explosion yang
mengimplementasikan `Updatable`, membersihkan entitas nonaktif, mengurangi timer,
lalu memeriksa game over. Satu worker simulasi dipilih agar game over tidak
diperiksa di tengah siklus; worker input dapat berjalan bersamaan lewat queue.
Tidak ada update kosong yang ditambahkan ke kerangka kelas anggota lain.

Semua transisi memakai monitor engine, lalu lock world jika diperlukan. Modul
gameplay tidak boleh memanggil engine dari thread lain sambil memegang lock world
karena urutan lock akan terbalik. Renderer nantinya harus menggunakan snapshot
setelah lock dilepas. Queue dibatasi 256 command dan konsumsi 64 command per tick
agar spam input tidak menunda simulasi.

Pause membuang command tertunda dan membekukan semua update. Resume mengatur
ulang jam monotonic agar waktu pause tidak dihitung. Restart membuang queue dan
mereset acuan waktu. Menu/close/game over menghentikan worker; callback worker
lama dibedakan dengan nomor generasi sehingga tidak memperbarui sesi berikutnya.

LOSE berlaku saat nyawa habis atau waktu nol. WIN single-player memerlukan semua
enemy termasuk boss sudah dibersihkan dan pemain hidup pada exit. LOSE didahulukan
jika kedua kondisi bersamaan. Bonus dipanggil sekali melalui callback sesi.
Kegagalan update dicatat di log, menghentikan sesi ke menu, dan tersedia melalui
`getFailureMessage` untuk tampilan pesan. Menu CLI dan bonus co-op belum dipasang.

Tes F09 mencakup urutan update/ledakan baru, pause/resume, queue penuh, restart,
syarat WIN/LOSE, bonus sekali, worker terjadwal, dan pemulihan kegagalan worker.

## Input keyboard

`LanternaKeySource` membaca tombol nonblocking dari `Screen` yang sudah dibuka UI.
Huruf besar/kecil diperlakukan sama; tombol asing serta kombinasi Ctrl/Alt
diabaikan. Screen dipinjam, bukan dimiliki adapter: penutupan adapter tidak
menutup layar yang masih dipakai renderer.

`InputHandler` menerima sumber tombol, engine, dan `Map<InputKey, Command>`.
Binding aksi player disediakan saat API produksi Dhean tersedia: WASD untuk
gerak, Space untuk bomb, 1/2/3 untuk jenis bomb, dan Q untuk detonasi. Handler
tidak mengubah player langsung dan tidak menyediakan implementasi aksi pengganti.
Tombol sistem tidak dapat ditimpa binding gameplay:

| Tombol | Perilaku |
| --- | --- |
| Esc | Pause ketika PLAYING, resume ketika PAUSED; di state lain diabaikan |
| R | Restart sesi aktif/berakhir dan jalankan loop; ketika MENU diabaikan |
| M | Kembali ke menu dan hentikan simulasi |
| EOF | Tutup engine, worker input, dan sumber tombol |

Panggil `start` pada handler untuk menjalankan worker `game-input` yang terpisah
dari simulasi. Scheduler tetap berada dalam handler agar tidak memerlukan kelas
loop pembungkus. Gameplay selama pause/menu/WIN/LOSE ditolak oleh engine, sementara
input sistem tetap diproses. Kegagalan restart kembali ke menu; queue penuh dan
kegagalan input tersedia melalui `getFailureMessage`. Kegagalan pembacaan input
menjeda engine sebelum worker dihentikan, sehingga pemain tidak kehilangan
kontrol saat game terus berjalan.

`close` handler menghentikan worker dan menutup sumber tombol tepat sekali,
tetapi tidak mengambil alih engine. Pemilik UI menutup handler, engine, lalu
screen ketika keluar. Renderer Lanterna nantinya harus menggunakan
`synchronized(screen)` saat mengakses layar yang sama. Tidak boleh menunggu
penutupan handler sambil memegang monitor engine atau lock world.

Sudah diuji lewat terminal virtual Lanterna dan worker nyata: mapping, input
tanpa Enter, command yang hanya dieksekusi simulasi, kontrol saat pause,
restart gagal, EOF, queue penuh, serta penutupan ketika sumber input gagal.
Belum diuji pada terminal fisik dan belum dipasang pada `Main`, karena menu,
renderer, serta binding aksi player produksi belum tersedia. GUI/co-op menunggu
integrasi berikutnya; PR input ini tidak mengklaim keduanya selesai.
