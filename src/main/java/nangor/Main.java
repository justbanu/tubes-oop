package nangor;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Random;
import nangor.core.GameEngine;
import nangor.core.MapDefinition;
import nangor.core.MapValidationException;
import nangor.runtime.CommandQueue;
import nangor.runtime.GameLoop;
import nangor.runtime.KeyboardReader;
import nangor.terminal.RawTerminal;
import nangor.terminal.TerminalRenderer;
import nangor.gui.GameWindow;

public final class Main {
    private Main() { }
    public static void main(String[] args) {
        try { run(args); }
        catch (IOException | MapValidationException | IllegalArgumentException e) {
            System.err.println("Nangor Blast: " + e.getMessage()); System.exit(1);
        } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    private static void run(String[] args) throws IOException, MapValidationException, InterruptedException {
        boolean plain = false, gui = false, coop = false, kick = false; Path config = null, customMap = null; long seed = System.nanoTime();
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--plain" -> plain = true;
                case "--gui" -> gui = true;
                case "--coop" -> coop = true;
                case "--kick" -> kick = true;
                case "--map" -> { if (++i == args.length) throw new IllegalArgumentException("--map memerlukan file"); customMap = Path.of(args[i]); }
                case "--config" -> { if (++i == args.length) throw new IllegalArgumentException("--config memerlukan direktori"); config = Path.of(args[i]); }
                case "--seed" -> { if (++i == args.length) throw new IllegalArgumentException("--seed memerlukan angka"); seed = Long.parseLong(args[i]); }
                case "--help" -> { System.out.println("java -jar build/nangor-blast.jar [--gui | --plain] [--coop] [--kick] [--map FILE] [--config DIR] [--seed NUMBER]"); return; }
                default -> throw new IllegalArgumentException("Opsi tidak dikenal: " + args[i]);
            }
        }
        if (gui && plain) throw new IllegalArgumentException("--gui tidak dapat digabung dengan --plain");
        MapDefinition map = customMap == null ? MapDefinition.load(config) : nangor.gui.MapDraft.load(customMap).validate();
        if (gui) {
            if (java.awt.GraphicsEnvironment.isHeadless()) throw new IllegalArgumentException("GUI memerlukan desktop grafis");
            nangor.gui.GameAssets.preload();
            long selectedSeed = seed; boolean selectedCoop = coop;
            javax.swing.SwingUtilities.invokeLater(() -> {
                GameWindow window = new GameWindow(map, selectedSeed);
                window.setModes(selectedCoop, true); window.setVisible(true);
            });
            return;
        }
        Thread.currentThread().setName("game-owner");
        GameEngine engine = new GameEngine(map, new Random(seed), System::nanoTime);
        engine.configure(coop, kick);
        CommandQueue<Integer> queue = new CommandQueue<>(256);
        Thread keyboard = new Thread(new KeyboardReader(System.in, queue), "keyboard-reader");
        keyboard.setDaemon(true);
        RawTerminal terminal = plain ? null : RawTerminal.open();
        try {
            keyboard.start();
            new GameLoop(engine, queue, new TerminalRenderer(System.out, !plain)).run();
        } finally {
            keyboard.interrupt();
            if (terminal != null) terminal.close();
        }
    }
}
