package nangorblast.input;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.screen.TerminalScreen;
import com.googlecode.lanterna.terminal.virtual.DefaultVirtualTerminal;

class LanternaKeySourceTest {
    @Test
    void translatesSupportedCharactersWithoutDependingOnLetterCase() {
        var expected = Map.ofEntries(
                Map.entry('w', InputKey.W), Map.entry('a', InputKey.A),
                Map.entry('s', InputKey.S), Map.entry('d', InputKey.D),
                Map.entry(' ', InputKey.SPACE), Map.entry('1', InputKey.ONE),
                Map.entry('2', InputKey.TWO), Map.entry('3', InputKey.THREE),
                Map.entry('q', InputKey.Q), Map.entry('r', InputKey.R),
                Map.entry('m', InputKey.M));
        expected.forEach((character, key) -> {
            assertEquals(Optional.of(key), LanternaKeySource.translate(
                    new KeyStroke(character, false, false)));
            assertEquals(Optional.of(key), LanternaKeySource.translate(
                    new KeyStroke(Character.toUpperCase(character), false, false)));
        });
    }

    @Test
    void ignoresUnknownKeysAndTerminalShortcuts() {
        assertTrue(LanternaKeySource.translate(null).isEmpty());
        assertTrue(LanternaKeySource.translate(new KeyStroke('x', false, false)).isEmpty());
        assertTrue(LanternaKeySource.translate(new KeyStroke('d', true, false)).isEmpty());
        assertTrue(LanternaKeySource.translate(new KeyStroke('d', false, true)).isEmpty());
        assertTrue(LanternaKeySource.translate(new KeyStroke(KeyType.Tab)).isEmpty());
        assertEquals(Optional.of(InputKey.ESCAPE),
                LanternaKeySource.translate(new KeyStroke(KeyType.Escape)));
        assertEquals(Optional.of(InputKey.EOF),
                LanternaKeySource.translate(new KeyStroke(KeyType.EOF)));
    }

    @Test
    void translatesIndependentControlsForSecondPlayer() {
        var expected = Map.of(KeyType.ArrowUp, InputKey.UP, KeyType.ArrowDown, InputKey.DOWN,
                KeyType.ArrowLeft, InputKey.LEFT, KeyType.ArrowRight, InputKey.RIGHT, KeyType.Enter, InputKey.ENTER);
        expected.forEach((key, action) -> assertEquals(Optional.of(action),
                LanternaKeySource.translate(new KeyStroke(key))));
        assertEquals(Optional.of(InputKey.ZERO), LanternaKeySource.translate(new KeyStroke('0', false, false)));
    }

    @Test
    void pollsVirtualTerminalWithoutEnterAndDoesNotOwnTheScreen() throws Exception {
        var terminal = new DefaultVirtualTerminal();
        try (var screen = new TerminalScreen(terminal)) {
            screen.startScreen();
            var source = new LanternaKeySource(screen);
            assertTrue(source.pollKey().isEmpty());
            terminal.addInput(new KeyStroke('w', false, false));
            assertEquals(Optional.of(InputKey.W), source.pollKey());
            source.close();
            // Menutup adapter tidak mengambil alih lifecycle layar pemilik UI.
            terminal.addInput(new KeyStroke('q', false, false));
            assertEquals(Optional.of(InputKey.Q), source.pollKey());
        }
    }
}
