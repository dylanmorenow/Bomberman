package nangorblast.input;

import nangorblast.model.GameWorld;

/** Command pattern: setiap tombol diubah menjadi objek Command lalu dimasukkan ke queue. */
public interface Command {
    void execute(GameWorld world);
}
