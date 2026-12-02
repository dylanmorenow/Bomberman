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
        return Optional.ofNullable(switch (stroke.getKeyType()) {
            case Escape -> InputKey.ESCAPE;
            case ArrowUp -> InputKey.UP;
            case ArrowDown -> InputKey.DOWN;
            case ArrowLeft -> InputKey.LEFT;
            case ArrowRight -> InputKey.RIGHT;
            case Enter -> InputKey.ENTER;
            case Character -> characterKey(stroke.getCharacter());
            default -> null;
        });
    }

    private static InputKey characterKey(Character character) {
        if (character == null) {
            return null;
        }
        return switch (Character.toLowerCase(character)) {
            case 'w' -> InputKey.W;
            case 'a' -> InputKey.A;
            case 's' -> InputKey.S;
            case 'd' -> InputKey.D;
            case ' ' -> InputKey.SPACE;
            case '1' -> InputKey.ONE;
            case '2' -> InputKey.TWO;
            case '3' -> InputKey.THREE;
            case '7' -> InputKey.SEVEN;
            case '8' -> InputKey.EIGHT;
            case '9' -> InputKey.NINE;
            case '0' -> InputKey.ZERO;
            case 'q' -> InputKey.Q;
            case 'r' -> InputKey.R;
            case 'm' -> InputKey.M;
            default -> null;
        };
    }
}
