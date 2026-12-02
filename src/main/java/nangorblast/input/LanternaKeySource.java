package nangorblast.input;

import java.io.IOException;
import java.util.Objects;
import java.util.Optional;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.screen.Screen;

/**
 * Meminjam Screen yang sudah dibuka pemilik UI; close tidak menutup layar itu.
 * Renderer yang memakai layar sama harus melakukan akses di synchronized(screen).
 */
public final class LanternaKeySource implements KeySource {
    private final Screen screen;

    public LanternaKeySource(Screen screen) {
        this.screen = Objects.requireNonNull(screen);
    }

    @Override
    public Optional<InputKey> pollKey() throws IOException {
        synchronized (screen) {
            return translate(screen.pollInput());
        }
    }

    static Optional<InputKey> translate(KeyStroke stroke) {
        if (stroke == null) {
            return Optional.empty();
        }
        if (stroke.getKeyType() == KeyType.EOF) {
            return Optional.of(InputKey.EOF);
        }
        // Shortcut terminal (misalnya Ctrl+D) bukan perintah gerak.
        if (stroke.isCtrlDown() || stroke.isAltDown()) {
            return Optional.empty();
        }
        if (stroke.getKeyType() == KeyType.Escape) {
            return Optional.of(InputKey.ESCAPE);
        }
        if (stroke.getKeyType() != KeyType.Character || stroke.getCharacter() == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(switch (Character.toLowerCase(stroke.getCharacter())) {
            case 'w' -> InputKey.W;
            case 'a' -> InputKey.A;
            case 's' -> InputKey.S;
            case 'd' -> InputKey.D;
            case ' ' -> InputKey.SPACE;
            case '1' -> InputKey.ONE;
            case '2' -> InputKey.TWO;
            case '3' -> InputKey.THREE;
            case 'q' -> InputKey.Q;
            case 'r' -> InputKey.R;
            case 'm' -> InputKey.M;
            default -> null;
        });
    }
}
