"""Build the illustrated Green Garden field guide from its images and live game captures."""
from pathlib import Path
import os

import pymupdf as pdf

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
UI = ROOT / "src/main/resources/assets/green-garden/ui"
CAPTURES = HERE / "booklet"
FONT_DIR = Path(os.environ.get("WINDIR", "C:/Windows")) / "Fonts"
W, H = 600, 800
M = 38
TOTAL = 10


def rgb(hex_code):
    return tuple(int(hex_code[i:i + 2], 16) / 255 for i in (0, 2, 4))


INK = rgb("102821")
JADE = rgb("203E33")
LEAF = rgb("405B47")
RIM = rgb("765C30")
GOLD = rgb("EFC16B")
PALE = rgb("FAEFD6")
PAPER = rgb("ECDFC2")
MUTED = rgb("C3D0AC")
CYAN = rgb("99DEE9")
RUST = rgb("964327")


def box(page, coords, fill, stroke=None, radius=.052):
    page.draw_rect(pdf.Rect(coords), color=stroke, fill=fill, width=1, radius=radius or None)


def text(page, word, x, y, size, color=PALE, bold=False):
    page.insert_text((x, y), word, fontsize=size, fontname="UIBold" if bold else "UI",
                     color=color)


def paragraph(page, words, coords, size=13, color=INK, bold=False):
    spare = page.insert_textbox(pdf.Rect(coords), words, fontsize=size, lineheight=1.25,
                                fontname="UIBold" if bold else "UI", color=color)
    if spare < -.01:
        raise ValueError(f"Page {page.number + 1} overflow by {-spare:.1f} pt: {words[:65]}")


def image(page, file, coords):
    page.insert_image(pdf.Rect(coords), filename=str(file), keep_proportion=False)


def new_page(doc, category=None, title=None, subtitle=None):
    page = doc.new_page(width=W, height=H)
    page.insert_font(fontname="UI", fontfile=str(FONT_DIR / "segoeui.ttf"))
    page.insert_font(fontname="UIBold", fontfile=str(FONT_DIR / "segoeuib.ttf"))
    box(page, (0, 0, W, H), INK, radius=0)
    if category:
        box(page, (M, 37, M + 28, 41), GOLD, radius=0)
        text(page, category.upper(), M + 40, 44, 11, GOLD, True)
        text(page, title, M, 100, 41, PALE, True)
        paragraph(page, subtitle, (M, 113, W - M, 154), 13, MUTED)
        footer(page)
    return page


def footer(page):
    page.draw_line((M, 751), (W - M, 751), color=RIM, width=1)
    text(page, "NANGOR BLAST   /   IF2010   /   KELOMPOK M", M, 775, 10, MUTED, True)
    text(page, f"{page.number + 1:02d} / {TOTAL}", W - M - 35, 775, 10, GOLD, True)


def panel(page, coords, title, description, accent=GOLD, light=True, size=13):
    x, y, right, bottom = coords
    box(page, coords, PALE if light else JADE, None if light else RIM)
    box(page, (x + 15, y + 17, x + 20, y + 36), accent, radius=.1)
    text(page, title, x + 30, y + 33, 17, INK if light else PALE, True)
    paragraph(page, description, (x + 16, y + 39, right - 16, bottom - 6),
              size, INK if light else MUTED)


def label(page, number, left, top):
    center = pdf.Point(left, top)
    page.draw_circle(center, 10, color=INK, fill=GOLD, width=1.5)
    text(page, str(number), left - 3.5, top + 4, 10.5, INK, True)


def strip(page, y, title, body):
    box(page, (M, y, W - M, y + 58), JADE, RIM)
    text(page, title, M + 16, y + 24, 14, GOLD, True)
    paragraph(page, body, (M + 16, y + 29, W - M - 11, y + 55), 10.8, PALE)


def cover(doc):
    page = new_page(doc)
    image(page, HERE / "booklet-cover.jpg", (0, 0, W, H))
    image(page, UI / "wordmark.png", (102, 44, 498, 238))
    box(page, (103, 251, 497, 288), INK, RIM)
    paragraph(page, "GREEN GARDEN   /   BUKLET PROYEK", (125, 259, 478, 282), 15, PALE, True)
    box(page, (M, 662, W - M, 742), INK, RIM)
    text(page, "IF2010 PEMROGRAMAN BERORIENTASI OBJEK", M + 17, 692, 15, GOLD, True)
    text(page, "Milestone 2    /    Kelompok M    /    2026–2027", M + 17, 718, 11.5, PALE)
    footer(page)


def screens(doc):
    page = new_page(doc, "01  /  LAYAR GAME", "Masuk ke Green Garden",
                    "Lobi bergambar, arena 3D, dan informasi yang dibaca sambil bergerak.")
    image(page, CAPTURES / "lobby.jpg", (62, 155, 538, 423))
    box(page, (62, 393, 215, 423), INK, RIM)
    text(page, "LOBI CO-OP", 75, 414, 13, GOLD, True)
    image(page, CAPTURES / "arena.jpg", (62, 435, 538, 703))
    for number, x, y in ((1, 213, 446), (2, 314, 445), (3, 220, 681), (4, 328, 680)):
        label(page, number, x, y)
    text(page, "1  Status pemain    2  Waktu dan skor    3  Pilihan bom    4  Progres arena",
         M, 734, 11.8, GOLD, True)


def controls(doc):
    page = new_page(doc, "02  /  PANDUAN PEMAIN", "Kontrol dalam satu layar",
                    "P1 memakai sisi kiri keyboard. P2 memakai tombol panah dan angka 7–9.")
    box(page, (M, 165, W - M, 465), PALE)
    text(page, "AKSI", M + 15, 196, 13, LEAF, True)
    text(page, "PEMAIN 1", 280, 196, 14, INK, True)
    text(page, "PEMAIN 2", 428, 196, 14, INK, True)
    rows = [
        ("Gerak", "W A S D", "Tombol panah"), ("Pasang bom", "Spasi", "Enter"),
        ("Normal / Pumped / Remote", "1  /  2  /  3", "7  /  8  /  9"),
        ("Detonasi Remote", "Q", "0"), ("Jeda / ulang / menu", "Esc  /  R  /  M", "Kontrol bersama"),
    ]
    for i, (action, one, two) in enumerate(rows):
        y = 207 + i * 48
        box(page, (M + 10, y, W - M - 10, y + 41), PAPER)
        text(page, action, M + 22, y + 25, 13, INK, True)
        text(page, one, 280, y + 25, 13, INK)
        text(page, two, 428, y + 25, 13, INK)
    panel(page, (M, 478, W - M, 575), "Ubah jenis bom di arena",
          "Klik kartu bom atau tekan angka. Kartu aktif dan miniatur di tangan Deeper mengikuti pilihan. Gembok hilang setelah Remote Detonator diambil.")
    strip(page, 589, "F2   /   Audio", "Audio bisa dihidupkan dan dibisukan dari keyboard, lobi, atau menu jeda.")
    strip(page, 657, "Jalankan GUI", r"gradlew.bat installDist   lalu   build\install\nangor-blast\bin\nangor-blast.bat --gui")


def equipment(doc):
    page = new_page(doc, "03  /  PERLENGKAPAN", "Kenali tiga bom",
                    "Bom aktif meledak berantai. Jangkauan berhenti saat ledakan bertemu penghalang.")
    image(page, CAPTURES / "bombs.jpg", (38, 155, 562, 343))
    entries = [
        ("Normal", "Fuse 3 detik. Hancurkan peti dan buka jalur. Memberi 1 damage pada Draco yang rentan."),
        ("Pumped", "Fuse 4,5 detik. Hancurkan Reinforced Block. Memberi 2 damage pada Draco yang rentan."),
        ("Remote", "Menunggu detonasi. Ambil Remote Detonator, pilih bom ini, lalu pakai Q atau 0."),
    ]
    for i, (name, description) in enumerate(entries):
        left = M + i * 177
        panel(page, (left, 355, left + 169, 507), name, description, (GOLD, rgb("D67841"), CYAN)[i], size=12)
    panel(page, (M, 520, W - M, 611), "Bom menutup jalur",
          "Bergerak ke arah bom yang terpasang untuk menendangnya. Gunakan tikungan atau block permanen untuk berlindung dari garis ledakan.")
    panel(page, (M, 624, W - M, 732), "Power-up",
          "Tambah kapasitas, jangkauan, kecepatan, dan nyawa, atau buka Remote. Deeper mulai dengan tiga nyawa, satu slot bom, dan daya ledak satu tile.", light=False)


def draco(doc):
    page = new_page(doc, "04  /  CATATAN BOSS", "Empat serangan Draco",
                    "Draco mempunyai 8 HP. Fase kedua dimulai pada 4 HP. Peringatan mengunci area selama 1 detik.")
    image(page, HERE / "draco-dossier.jpg", (M, 162, W - M, 395))
    entries = [
        ("Fire Breath", "Semburan satu garis. Fase 2 memotong durasi dari 1 detik menjadi 0,5 detik."),
        ("Bite", "Gigitan di depan. Jangkauan bertambah dari satu menjadi dua tile pada Fase 2."),
        ("Swoop", "Terjang garis target. Fase 2 memotong durasi dari 1 detik menjadi 0,5 detik."),
        ("Wing Gust", "Hembusan melingkar. Area naik dari 8 menjadi 24 tile, sebelum dipotong batas arena."),
    ]
    for i, (title, body) in enumerate(entries):
        left, y = M + (i % 2) * 267, 407 + (i // 2) * 112
        panel(page, (left, y, left + 257, y + 104), title, body, GOLD, size=11.5)
    strip(page, 638, "Bidik jeda setelah Fire Breath atau Swoop",
          "Draco rentan selama 4 detik pertama dari cooldown 5 detik. Pumped memberi 2 damage.")
    text(page, "Latihan Draco: jalankan --gui --practice, lalu tekan R untuk mencoba ulang.", M, 727, 11, MUTED)


def modes(doc):
    page = new_page(doc, "05  /  MODE BERMAIN", "Sendiri atau berdua",
                    "Pilih mode lewat argumen saat menjalankan Nangor Blast.")
    panel(page, (M, 160, 294, 295), "Solo", "Kalahkan lima musuh biasa dan Draco. Capai pintu keluar sebelum 300 detik habis."
          " Skor bertambah ketika musuh dikalahkan atau sesi dimenangkan.")
    panel(page, (306, 160, 562, 295), "Co-op  /  --coop", "Kalahkan Draco dan bawa satu pemain hidup ke pintu keluar. P1 emas dan P2 biru."
          " Skor dan waktu dibagi. Nyawa serta bom tetap per pemain.", CYAN)
    image(page, CAPTURES / "practice.jpg", (65, 302, 535, 566))
    panel(page, (M, 574, W - M, 663), "Latihan Draco  /  --practice",
          "Mulai dekat Draco dengan Pumped terpilih dan Remote terbuka. Panel latihan menunjukkan serangan dan sisa waktu rentan.",
          light=False, size=12)
    strip(page, 677, "Buat layout sendiri", "Jalankan --edit FILE, tekan V untuk validasi dan Enter untuk simpan. Mainkan dengan --map FILE.")


def architecture(doc):
    page = new_page(doc, "06  /  ARSITEKTUR", "Satu simulasi, dua tampilan",
                    "Terminal dan arena 3D membaca aturan yang sama. Renderer memakai salinan frame.")
    nodes = [
        ("CLI / GardenGame", "UI membaca input dan snapshot."),
        ("InputHandler", "PlayerCommands mengantre aksi."),
        ("GameSnapshot", "Block, sprite, status, skor, dan waktu."),
        ("GameEngine", "State sesi, timer, antrean, dan worker."),
        ("SessionFactory", "Memvalidasi map dan membentuk dunia."),
        ("GameSession", "Aturan skor, nyawa, dan keluar."),
        ("MapGrid / GameMap", "Lantai, block, spawn, dan pintu."),
        ("GameWorldImplementation", "Registry entitas dan lock."),
        ("Entity / Updatable", "Player, Bomb, Explosion, PowerUp."),
        ("Enemy / Boss", "Strategi gerak, HP, dan pola serangan."),
    ]
    for i, (name, detail) in enumerate(nodes):
        x, y = M + i % 2 * 270, 163 + (i // 2) * 85
        box(page, (x, y, x + 254, y + 67), JADE if i % 2 else PALE, RIM)
        color = PALE if i % 2 else INK
        text(page, name, x + 13, y + 26, 15, color, True)
        text(page, detail, x + 13, y + 48, 11.4, MUTED if i % 2 else LEAF)
        if i % 2 == 0:
            page.draw_line((x + 256, y + 33), (x + 268, y + 33), color=GOLD, width=1.7)
        if i < 8:
            page.draw_line((x + 127, y + 69), (x + 127, y + 82), color=GOLD, width=1.7)
    panel(page, (M, 599, W - M, 721), "Kelas inti",
          "Enemy mewarisi Entity dan Boss mewarisi Enemy. Entity dinamis mengimplementasikan Updatable. GameSnapshot menyalin nilai di bawah lock. Musik dan efek arena membaca perubahan itu tanpa mengubah simulasi.", light=False)


def patterns(doc):
    page = new_page(doc, "07  /  CATATAN TEKNIS", "Pola desain dan SOLID",
                    "Pola berikut terlihat langsung di kelas dan kontrak yang dipakai proyek.")
    entries = [
        ("Command", "PlayerCommands membungkus input sebagai aksi. CLI dan GUI menaruh command ke antrean engine yang sama."),
        ("Strategy", "MovementStrategy memilih patroli atau pengejaran. AttackPattern menentukan area, durasi, dan efek serangan Draco."),
        ("Observer", "EnemyObserver menerima kekalahan sekali. GameSession menambahkan skor tanpa membuat musuh bergantung pada UI."),
        ("Factory", "EntityFactory membentuk entitas. GreenGardenSessionFactory merakit dunia pada Start atau Restart."),
        ("State", "Cooldown, Warning, Attacking, dan Defeated memisahkan perilaku Draco. GUI memakai fase untuk memilih animasi dan suara."),
    ]
    for i, (title, body) in enumerate(entries):
        panel(page, (M, 159 + i * 83, W - M, 236 + i * 83), title, body, GOLD, i % 2 == 0, 11.2)
    panel(page, (M, 585, W - M, 728), "Tiga prinsip SOLID",
          "SRP: loader, validator, dan renderer memegang tugas berbeda.\n"
          "OCP: pola baru mengikuti kontrak AttackPattern.\n"
          "DIP: GameEngine menerima SessionFactory dan InputHandler menerima KeySource.",
          light=False)


def team(doc):
    page = new_page(doc, "08  /  KONTRIBUSI", "Kelompok M",
                    "IF2010 Pemrograman Berorientasi Objek  /  2026–2027")
    members = [
        ("Dylan Moreno", "18225048", "Fondasi proyek, F00 dan F09, integrasi input, CLI, GUI, co-op, dan rilis."),
        ("Dhean Zhafirkhalis Mudtiza", "18225092", "F01–F03, interaksi pemain dengan bom, dan Bomb Kick."),
        ("Muhammad Daffa Al Ghifari", "18223016", "F05, pathfinding musuh, Draco, pola serangan, dan bonus kreativitas."),
        ("Alexander Stefan Wijaya", "18225072", "F04 dan F06–F08, validasi map, serta Map Maker."),
    ]
    for i, (name, number, detail) in enumerate(members):
        y = 160 + 96 * i
        panel(page, (M, y, W - M, y + 85), name, detail, GOLD, i % 2 == 0, 11.5)
        text(page, number, 472, y + 33, 12, LEAF if i % 2 == 0 else GOLD, True)
    panel(page, (M, 552, W - M, 723), "Dari terminal ke arena 3D",
          "Rancangan awal membagi engine, world, input, dan gameplay. Snapshot simbol berkembang menjadi data block, sprite, dan efek. "
          "Lanterna menggambar terminal, sementara jMonkeyEngine merender model GLB. Versi jungle menambahkan ilustrasi, font Canopy, "
          "musik menu dan arena, serta pose Draco yang mengikuti siklus serangannya.", light=False)


def demo(doc):
    page = new_page(doc, "09  /  CHECKLIST DEMO", "Siapkan sesi uji",
                    "Gunakan build distribusi agar aset yang diuji sama dengan yang diterima pemain.")
    strip(page, 161, "Build dan pengujian",
          "gradlew.bat test installDist distZip   /   ZIP di build/distributions   /   Log di logs/game.log")
    scenarios = [
        ("Lobi dan audio", "Mulai dengan --gui. Bandingkan trek lobi dengan arena, lalu tekan F2 untuk membisukan."),
        ("Bom dan ledakan", "Pilih Pumped, pasang dekat Reinforced Block, lalu berlindung. Coba rangkaian dua bom."),
        ("Draco", "Buka --gui --practice. Hindari warning dan serang selama rentan setelah Fire Breath atau Swoop."),
        ("Jeda dan ulang", "Tekan Esc saat fuse berjalan. Lanjutkan, lalu tekan R dan cek timer dan posisi awal."),
        ("Co-op dan editor", "Pastikan kedua pemain punya pilihan bom sendiri. Validasi dan jalankan layout yang disimpan."),
    ]
    for i, (title, body) in enumerate(scenarios):
        panel(page, (M, 231 + i * 83, W - M, 306 + i * 83), title, body, GOLD, i % 2 == 0, 11.3)
    label_rect = pdf.Rect(M - 3, 687, 254, 719)
    text(page, "Repositori Nangor Blast", M, 710, 14, GOLD, True)
    page.insert_link({"kind": pdf.LINK_URI, "from": label_rect,
                      "uri": "https://github.com/dylanmorenow/Bomberman"})


def main():
    with pdf.open() as doc:
        for section in (cover, screens, controls, equipment, draco, modes, architecture, patterns, team, demo):
            section(doc)
        doc.set_metadata({"title": "Nangor Blast — Green Garden", "author": "IF2010 Kelompok M",
                          "subject": "Panduan pemain dan buklet pengembangan", "keywords": "Nangor Blast, Green Garden, IF2010"})
        doc.set_toc([[1, title, i] for i, title in enumerate(("Cover", "Layar Game", "Kontrol", "Bom", "Draco", "Mode",
                    "Arsitektur", "Pola Desain", "Tim", "Demo"), 1)])
        doc.subset_fonts()
        doc.save(ROOT / "doc/Buklet-Nangor-Blast.pdf", garbage=4, deflate=True)


if __name__ == "__main__":
    main()
