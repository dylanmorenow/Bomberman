package nangorblast;

import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

import org.slf4j.LoggerFactory;

import nangorblast.core.GameEngine;
import nangorblast.core.GreenGardenSessionFactory;
import nangorblast.core.PlayMode;
import nangorblast.map.InvalidMapException;
import nangorblast.ui.CliGame;
import nangorblast.ui.MapMaker;
import nangorblast.ui.garden.GardenGame;

public final class Main {
    private Main() { }

    public static void main(String[] args) {
        if (args.length == 2 && args[0].equals("--edit") && !args[1].isBlank() && !args[1].startsWith("--")) {
            try {
                MapMaker.run(Path.of(args[1]));
            } catch (InvalidPathException | InvalidMapException | IOException failure) {
                System.err.println("Editor gagal dibuka. " + failure.getMessage());
            }
            return;
        }
        String mapPath = null;
        boolean gui = false;
        PlayMode mode = PlayMode.SOLO;
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--gui") && !gui) {
                gui = true;
            } else if (args[i].equals("--coop") && mode == PlayMode.SOLO) {
                mode = PlayMode.COOP;
            } else if (args[i].equals("--practice") && mode == PlayMode.SOLO) {
                mode = PlayMode.DRACO_PRACTICE;
            } else if (args[i].equals("--map") && mapPath == null && i + 1 < args.length
                    && !args[i + 1].isBlank() && !args[i + 1].startsWith("--")) {
                mapPath = args[++i];
            } else {
                System.err.println("Penggunaan: nangor-blast [--gui] [--coop | --practice] [--map FILE]"
                        + " atau nangor-blast --edit FILE");
                return;
            }
        }
        var sessionFactory = new GreenGardenSessionFactory(mapPath, mode);
        if (gui) {
            GardenGame.launch(sessionFactory, mode);
            return;
        }
        try (var engine = new GameEngine(sessionFactory)) {
            CliGame.run(engine, mode);
        } catch (IOException terminalFailure) {
            LoggerFactory.getLogger(Main.class).error("Terminal tidak dapat dibuka", terminalFailure);
            System.err.println("Terminal tidak dapat dibuka. Jalankan dari terminal interaktif.");
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}
