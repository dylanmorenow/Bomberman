package nangorblast.ui;

import nangorblast.model.GameWorld;

/**
 * View pada MVC. Logika game tidak tahu cara menggambar.
 * Implementasi: CliRenderer (Lanterna) dan SwingRenderer (bonus B01 GUI).
 */
public interface Renderer {
    void render(GameWorld world);
    void close();
}
