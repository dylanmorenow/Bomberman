package nangorblast.model;

/** Objek yang diperbarui setiap tick game loop. Semua waktu memakai delta-time (detik). */
public interface Updatable {
    void update(double dtSeconds, GameWorld world);
}
