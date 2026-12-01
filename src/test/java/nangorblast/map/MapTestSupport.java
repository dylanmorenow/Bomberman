package nangorblast.map;

import java.util.ArrayList;
import java.util.List;

/** Bantuan test: map Green Garden dalam bentuk daftar baris. */
final class MapTestSupport {
    static final String GREEN_GARDEN = "config/green_garden.txt";

    static final List<String> VALID = List.of(
            "##############",
            "#P..D...D...X#",
            "#.#.###.#.D..#",
            "#.#...#..E##.#",
            "#D..R...R....#",
            "###.###.###E.#",
            "#.E.D...#....#",
            "#.###.#...B..#",
            "#E....D.....E#",
            "##############");

    private MapTestSupport() { }

    /** Salin VALID lalu ganti karakter di (x, y). */
    static List<String> with(int x, int y, char c) {
        List<String> rows = new ArrayList<>(VALID);
        StringBuilder row = new StringBuilder(rows.get(y));
        row.setCharAt(x, c);
        rows.set(y, row.toString());
        return rows;
    }
}
