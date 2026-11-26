# Green Garden — paket aset 2.5D awal

Lihat [paket model 3D Green Garden](3d/README.md) untuk aset GUI 3D.

Tujuh PNG untuk menguji arah visual GUI Nangor Blast. Aset dibuat menggunakan
ImageGen bawaan, berdasarkan konsep arena pada `reference/arena-concept.png`.
Ini adalah gambar raster bergaya 3D, bukan model `.blend`/`.glb` atau animasi.

## Isi dan lokasi

File produksi awal berada di `src/main/resources/assets/green-garden/` agar
nanti dapat dimuat sebagai resource Java dan ikut masuk distribusi Gradle.

| File | Penggunaan |
| --- | --- |
| `floor.png` | Tile lantai batu kapur, tekstur penuh tanpa alpha |
| `stone-block.png` | Indestructible Block (`#`) |
| `wood-crate.png` | Destructible Block (`D`) |
| `reinforced-block.png` | Reinforced Block (`R`) dengan penguat kuningan |
| `normal-bomb.png` | Normal Bomb, sumbu belum menyala |
| `exit-arch.png` | Pintu keluar (`X`) |
| `player-idle.png` | Deeper, satu pose idle menghadap depan |
| `manifest.json` | Dimensi, batas isi, titik pijak, dan usulan ukuran tampilan |

Semua PNG berukuran 1254 × 1254. Keenam sprite objek memiliki alpha transparan;
lantai sengaja tidak transparan. PNG disimpan tanpa mengubah output sumber.
Prompt dan catatan referensi tersedia di `prompts.json`.

## Arah visual dan cara menggambar

- Batu kapur hangat, kayu oak dengan cat jade aus, serta kuningan tua.
- Perspektif orthographic-style tanpa rotasi diagonal pada grid; cahaya dari
  kiri atas. Ini arahan visual hasil generasi, bukan kalibrasi kamera 3D fisik.
- Block dibuat rendah untuk mengurangi penutupan player/tile di belakangnya.
- `bounds` pada manifest berbentuk `[left, top, right, bottom]`, dengan batas
  kanan/bawah eksklusif. Batas dihitung dari alpha > 8 untuk mengabaikan piksel
  yang hampir transparan; lantai menggunakan seluruh gambar.
- Crop hanya ketika menggambar, bukan memodifikasi sumber. Width tampilan adalah
  `displayWidthTiles × lebarTile`; height mengikuti rasio bounds, tanpa distorsi.
  Jangkar sprite berada di tengah bawah isi, pada titik pijak tile.
- Gambar lantai dahulu, lalu objek menurut urutan baris dari belakang ke depan.
  `floorPreviewRatio` adalah rasio tinggi baris terhadap lebar tile untuk
  percobaan visual. Ukuran ini belum menjadi kontrak renderer produksi.

## Membuka preview

Dari root repository jalankan:

```powershell
python -m http.server 8766 --bind 127.0.0.1
```

Lalu buka `http://127.0.0.1:8766/art/green-garden/preview.html` di browser.
Hentikan server dengan Ctrl+C setelah selesai. Preview membutuhkan HTTP untuk
membaca manifest dan map; jangan membuka HTML langsung lewat `file://`.

`preview.png` adalah hasil tangkapan browser dari aset yang benar-benar disusun,
bukan gambar arena baru hasil generasi. Preview membaca layout 14 × 10 dari
`config/green_garden.txt`; E/B merupakan penanda musuh yang belum memiliki aset.
Satu bomb ditambahkan sebagai sampel, bukan perubahan konfigurasi map.
Overlay bahaya hanya contoh warna, tidak menghitung aturan ledakan F03.

## Pemeriksaan dan batas paket

Sudah diperiksa: tujuh PNG dapat didekode, dimensi/bounds valid, keenam objek
memiliki alpha, dan isi keenam sprite tidak menyentuh tepi kanvas. Preview browser berhasil
memuat tujuh aset, galeri, serta kontrol grid/bahaya/penanda. Skala tile 48, 64,
dan 84 piksel juga diuji. Hasil default diperiksa secara visual di `preview.png`.

Paket belum dihubungkan ke SwingRenderer/Main. Idle player belum memiliki arah
belakang/samping atau walk cycle. Normal Enemy, Draco, power-up, Pumped/Remote
Bomb, animasi kehancuran, warning, dan explosion belum dibuat. Exit yang terlihat
bercahaya juga belum mewakili status terkunci/terbuka dalam gameplay.

File sumber aset dipisahkan dari PR gameplay. Perubahan pada PNG tidak mengubah
aturan map, collision, maupun pembagian implementasi anggota kelompok.
