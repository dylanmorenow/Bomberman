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
