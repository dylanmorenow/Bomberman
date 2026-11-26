# Model 3D Green Garden

Paket ini menyediakan 21 model GLB untuk tampilan Green Garden. Semua file
berada di resource Java pada `assets/green-garden/3d/`. Pratinjau di bawah
dirender dengan membuka kembali GLB yang sama.

![Pratinjau semua model 3D](preview.png)

| Kebutuhan GUI | Model |
| --- | --- |
| Lantai dan penghalang | `floor-tile`, `stone-block`, `wood-crate`, `reinforced-block` |
| Pintu keluar | `exit-arch` dan `exit-lock` untuk status terkunci |
| Pemain dan musuh | `deeper`, `enemy-patrol`, `enemy-chase`, `draco` |
| Bomb | `normal-bomb`, `pumped-bomb`, `remote-bomb` |
| Power-up | `powerup-bomb`, `powerup-fire`, `powerup-speed`, `powerup-remote`, `powerup-heart` |
| Efek pada tile | `warning-tile`, `explosion-tile`, `gust-tile` |

Satu unit mewakili satu tile. Model memakai Y-up dengan bagian depan menghadap
+Z. Origin berada di permukaan lantai. Draco sedikit melampaui satu tile karena
sayap dan ekornya. Gunakan posisi dan aturan engine untuk collision dan area
serangan. Di `manifest.json`, `width`, `depth`, dan `height` adalah ukuran dalam
unit tile, sedangkan `triangles` dihitung setelah GLB diimpor ulang.

Gambar `exit-lock` di depan arch untuk pintu terkunci. Gambar `warning-tile`
pada tile yang ditandai engine. `explosion-tile` dapat dipakai untuk ledakan dan
Fire Breath, sementara `gust-tile` menandai Wing Gust. Bite dan Swoop memakai
pose Draco dan overlay bahaya. Model bersifat statis. Rig dan animasi badan,
pergantian state visual, serta HUD menjadi pekerjaan integrasi GUI.

## Sumber dan pemeriksaan

Block batu, peti, reinforced block, pintu, dan Deeper dibuat dengan Tripo H2.5
dari referensi Green Garden milik proyek, lalu dirapikan di Blender. Normal
bomb dan 15 model tambahan dibuat di Blender. Lantai memakai tekstur dari
paket awal. Model Tripo mencantumkan sumbernya di manifest.
[Ketentuan Tripo Studio, §5.2.1](https://www.tripo3d.ai/terms)

Untuk membuat ulang 15 model tambahan atau memeriksa paket, jalankan dari root
repository dengan Blender 4.5 atau lebih baru:

```powershell
blender -b --python-exit-code 1 --python art/green-garden/3d/build_models.py
blender -b --python-exit-code 1 --python art/green-garden/3d/verify_models.py -- --render
```

Pemeriksaan membuka ulang setiap GLB dan mengecek mesh, material, tekstur
tertanam, ukuran tile, dan ketinggian dasar. Hilangkan `-- --render` untuk
melewati render preview.
