package nangorblast.ui;

import java.io.IOException;

import nangorblast.core.GameSnapshot;

/**
 * View pada MVC. Logika game tidak tahu cara menggambar.
 */
public interface Renderer {
    void render(GameSnapshot frame) throws IOException;
}
