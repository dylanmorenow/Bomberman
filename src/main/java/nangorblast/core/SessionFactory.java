package nangorblast.core;

/** Titik integrasi loader/validator/factory milik anggota lain ke F00. */
@FunctionalInterface
public interface SessionFactory {
    /**
     * Muat dan validasi map, lalu buat seluruh entitas dan score baru.
     * Bomb/explosion kosong; player dan mekanisme map memakai kondisi awal.
     * Setiap pemanggilan harus mengembalikan sesi dan world baru tanpa thread sendiri.
     */
    GameSession create() throws GameInitializationException;
}
