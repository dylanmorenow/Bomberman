package nangorblast.model;

/** Posisi tile pada grid map (x = kolom, y = baris, mulai dari 0). Immutable. */
public record Position(int x, int y) {

    /** Posisi satu tile ke arah d. */
    public Position move(Direction d) {
        return new Position(x + d.dx(), y + d.dy());
    }

    /** Jarak Manhattan, dipakai mis. untuk jarak deteksi Chase Enemy (3 tile). */
    public int distanceTo(Position other) {
        return Math.abs(x - other.x) + Math.abs(y - other.y);
    }
}
