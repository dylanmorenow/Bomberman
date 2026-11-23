# Progres implementasi Dylan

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
