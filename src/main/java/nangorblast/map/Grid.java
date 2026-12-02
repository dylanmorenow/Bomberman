package nangorblast.map;

import nangorblast.model.Position;

/**
 * Grid dua dimensi generik. Posisi memakai {@link Position}: x = kolom, y = baris, mulai dari 0.
 *
 * @param <T> tipe isi sel
 */
public interface Grid<T> {
    int width();

    int height();

    /**
     * @throws IndexOutOfBoundsException jika {@code p} berada di luar grid
     */
    T cellAt(Position p);

    default boolean inBounds(Position p) {
        return p != null && p.x() >= 0 && p.y() >= 0 && p.x() < width() && p.y() < height();
    }
}
