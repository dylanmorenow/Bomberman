package nangorblast;

import java.io.IOException;

import org.slf4j.LoggerFactory;

import nangorblast.core.GameEngine;
import nangorblast.core.GreenGardenSessionFactory;
import nangorblast.ui.CliGame;

public final class Main {
    private Main() { }

    public static void main(String[] args) {
        if (args.length != 0 && (args.length != 2 || !args[0].equals("--map") || args[1].isBlank())) {
            System.err.println("Penggunaan: nangor-blast [--map FILE]");
            return;
        }
        String mapPath = args.length == 0 ? null : args[1];
        try (var engine = new GameEngine(new GreenGardenSessionFactory(mapPath))) {
            CliGame.run(engine);
        } catch (IOException terminalFailure) {
            LoggerFactory.getLogger(Main.class).error("Terminal tidak dapat dibuka", terminalFailure);
            System.err.println("Terminal tidak dapat dibuka. Jalankan dari terminal interaktif.");
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}
