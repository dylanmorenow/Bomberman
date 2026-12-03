"""Build Canopy, an original angular bitmap face for Nangor Blast's GUI."""
from pathlib import Path

from PIL import Image, ImageDraw

TARGET = Path(__file__).resolve().parents[3] / "src/main/resources/assets/green-garden/ui"
# Each point is an (x, y) pair on a five-column, seven-row drawing grid.
GLYPHS = {
    "A": "06 01 10 30 41 46|03 43", "B": "06 00 30 41 42 33 03|33 44 45 36 06",
    "C": "41 30 10 01 05 16 36 45", "D": "06 00 30 41 45 36 06",
    "E": "40 00 06 46|03 33", "F": "40 00 06|03 33",
    "G": "41 30 10 01 05 16 36 45 43 23", "H": "00 06|40 46|03 43",
    "I": "00 20|10 16|06 26", "J": "40 45 36 16 05 04", "K": "00 06|40 03 46",
    "L": "00 06 46", "M": "06 00 23 40 46", "N": "06 00 46 40",
    "O": "10 30 41 45 36 16 05 01 10", "P": "06 00 30 41 42 33 03",
    "Q": "10 30 41 45 36 16 05 01 10|24 46", "R": "06 00 30 41 42 33 03|23 46",
    "S": "41 30 10 01 02 13 33 44 45 36 16 05", "T": "00 40|20 26",
    "U": "00 05 16 36 45 40", "V": "00 26 40",
    "W": "00 06 23 46 40", "X": "00 46|40 06", "Y": "00 23 40|23 26",
    "Z": "00 40 06 46",
    "0": "10 30 41 45 36 16 05 01 10|14 32", "1": "01 20 26|06 46",
    "2": "01 10 30 41 42 33 04 06 46", "3": "00 40 23 43 45 36 16 05",
    "4": "00 03 43|40 46", "5": "40 00 03 33 44 45 36 16 05",
    "6": "41 30 10 01 05 16 36 45 44 33 03", "7": "00 40 16",
    "8": "10 30 41 42 33 13 02 01 10|13 04 05 16 36 45 44 33",
    "9": "43 13 02 01 10 30 41 45 36 16 05",
    "[": "20 00 06 26", "]": "00 20 26 06", "-": "03 33", "/": "40 06",
    ".": "16", ":": "12|15", "!": "10 14|16", "?": "01 10 30 41 42 23 24|26",
    "+": "03 43|21 25", "=": "02 42|04 44", "%": "40 06|00 11|35 46",
    ",": "15 06", "'": "10 11", "(": "20 01 05 26", ")": "00 21 25 06",
    "_": "06 46", "&": "46 02 01 10 20 31 32 04 05 16 36 44",
}


def build():
    size, step, stroke, cell = 42, 4, 4, 40
    ordered = sorted(GLYPHS)
    image = Image.new("RGBA", (cell * 8, cell * ((len(ordered) + 7) // 8)), (255, 255, 255, 0))
    draw = ImageDraw.Draw(image)
    index = dict()
    for i, glyph in enumerate(ordered):
        x, y = i % 8 * cell, i // 8 * cell
        paths = [[(int(p[0]), int(p[1])) for p in path.split()] for path in GLYPHS[glyph].split("|")]
        left = min(px for path in paths for px, _ in path)
        right = max(px for path in paths for px, _ in path)
        for path in paths:
            points = [(x + 3 + (px - left) * step, y + 3 + py * step) for px, py in path]
            if len(points) > 1:
                draw.line(points, fill="white", width=stroke, joint="curve")
            for px, py in points:
                draw.ellipse((px - 2, py - 2, px + 1, py + 1), fill="white")
        width = (right - left) * step + 6
        index[glyph] = (x, y, width, width + 3)
    index.update({glyph.lower(): index[glyph] for glyph in GLYPHS if glyph.isalpha()})
    lines = [
        f'info face="Canopy" size={size} bold=1 italic=0 charset="" unicode=1 stretchH=100 smooth=1 aa=1 padding=0,0,0,0 spacing=1,1',
        f"common lineHeight=38 base=32 scaleW={image.width} scaleH={image.height} pages=1 packed=0",
        'page id=0 file="canopy.png"',
        f"chars count={len(index) + 1}",
        "char id=32 x=0 y=0 width=0 height=0 xoffset=0 yoffset=0 xadvance=10 page=0 chnl=15",
    ]
    for glyph, (x, y, width, advance) in sorted(index.items()):
        lines.append(f"char id={ord(glyph)} x={x} y={y} width={width} height=30 "
                     f"xoffset=0 yoffset=3 xadvance={advance} page=0 chnl=15")
    TARGET.mkdir(parents=True, exist_ok=True)
    image.save(TARGET / "canopy.png", optimize=True)
    (TARGET / "canopy.fnt").write_text("\n".join(lines) + "\n", encoding="utf-8")


if __name__ == "__main__":
    build()
