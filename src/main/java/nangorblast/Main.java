package nangorblast;

import java.io.IOException;

import org.slf4j.LoggerFactory;

import nangorblast.core.GameEngine;
import nangorblast.core.GreenGardenSessionFactory;
import nangorblast.ui.CliGame;
import nangorblast.ui.garden.GardenGame;

public final class Main {
    private Main() { }

    public static void main(String[] args) {
        String mapPath = null;
        boolean gui = false;
        boolean coop = false;
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--gui") && !gui) {
                gui = true;
            } else if (args[i].equals("--coop") && !coop) {
                coop = true;
            } else if (args[i].equals("--map") && mapPath == null && i + 1 < args.length
                    && !args[i + 1].isBlank() && !args[i + 1].startsWith("--")) {
                mapPath = args[++i];
            } else {
                System.err.println("Penggunaan: nangor-blast [--gui] [--coop] [--map FILE]");
                return;
            }
        }
        var sessionFactory = new GreenGardenSessionFactory(mapPath, coop);
        if (gui) {
            GardenGame.launch(sessionFactory, coop);
            return;
        }
        try (var engine = new GameEngine(sessionFactory)) {
            CliGame.run(engine, coop);
        } catch (IOException terminalFailure) {
            LoggerFactory.getLogger(Main.class).error("Terminal tidak dapat dibuka", terminalFailure);
            System.err.println("Terminal tidak dapat dibuka. Jalankan dari terminal interaktif.");
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}
