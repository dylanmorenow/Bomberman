package nangorblast.ui;

import java.io.IOException;

import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.screen.Screen;
import com.googlecode.lanterna.terminal.DefaultTerminalFactory;

import nangorblast.core.GameEngine;
import nangorblast.core.GameInitializationException;
import nangorblast.core.PlayMode;
import nangorblast.input.InputHandler;
import nangorblast.input.LanternaKeySource;
import nangorblast.input.PlayerCommands;
import nangorblast.model.GameState;

public final class CliGame {
    private CliGame() { }

    public static void run(GameEngine engine, PlayMode mode) throws IOException, InterruptedException {
        try (var screen = new DefaultTerminalFactory().setForceTextTerminal(true).createScreen()) {
            screen.startScreen();
            run(engine, screen, mode);
        }
    }

    static void run(GameEngine engine, Screen screen, PlayMode mode) throws IOException, InterruptedException {
        screen.setCursorPosition(null);
        var view = new CliRenderer(screen, mode);
        var notice = "";
        boolean help = false;
        try (var input = new InputHandler(new LanternaKeySource(screen), engine, PlayerCommands.bindings())) {
            while (!Thread.currentThread().isInterrupted()) {
                if (engine.getState() == GameState.MENU) {
                    view.menu(help, engine.getFailureMessage().orElse(input.getFailureMessage().orElse(notice)));
                    var key = screen.pollInput();
                    if (key != null) {
                        if (key.getKeyType() == KeyType.EOF) {
                            return;
                        }
                        Character choice = key.getCharacter();
                        if (help) {
                            if (key.getKeyType() == KeyType.Escape || Character.valueOf('m').equals(choice)) {
                                help = false;
                            }
                        } else if (choice != null && !key.isCtrlDown() && !key.isAltDown()) {
                            switch (choice) {
                                case '1' -> {
                                    notice = "";
                                    try {
                                        engine.start();
                                        engine.startLoop();
                                    } catch (GameInitializationException failure) {
                                        notice = failure.getMessage();
                                    }
                                }
                                case '2' -> {
                                    notice = "";
                                    help = true;
                                }
                                case '3' -> { return; }
                                default -> notice = "Pilihan tidak valid. Tekan 1, 2, atau 3.";
                            }
                        } else {
                            notice = "Pilihan tidak valid. Tekan 1, 2, atau 3.";
                        }
                    }
                } else {
                    if (!input.pollOnce()) {
                        return;
                    }
                    view.render(engine.snapshot());
                }
                Thread.sleep(25);
            }
        }
    }
}
