package nangor.gui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import nangor.core.GameCommand;
import nangor.core.GameEngine;
import nangor.core.MapDefinition;

public final class GuiRenderTest {
    private GuiRenderTest() { }
    public static void main(String[] args) throws Exception {
        MapDefinition map = MapDefinition.load(Path.of("config"));
        SwingUtilities.invokeAndWait(() -> {
            GameEngine engine = new GameEngine(map, new Random(17), () -> 0);
            engine.configure(true, true); engine.accept(GameCommand.Action.START);
            SwingRenderer renderer = new SwingRenderer(); renderer.render(engine.snapshot());
            for (int[] size : new int[][]{{756, 540}, {420, 300}, {1000, 500}}) {
                renderer.setSize(size[0], size[1]);
                BufferedImage image = new BufferedImage(size[0], size[1], BufferedImage.TYPE_INT_RGB);
                Graphics2D g = image.createGraphics(); renderer.paint(g); g.dispose();
                int cell = Math.min(size[0] / 14, size[1] / 10);
                int left = (size[0] - cell * 14) / 2, top = (size[1] - cell * 10) / 2;
                if (image.getRGB(left + cell / 2, top + cell / 2) != SwingRenderer.tileColor('#').getRGB())
                    throw new AssertionError("arena wall paint at " + size[0]);
                if (size[0] == 756) {
                    try {
                        Files.createDirectories(Path.of("build/gui"));
                        ImageIO.write(image, "png", Path.of("build/gui/arena.png").toFile());
                    } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
                }
            }
            for (char tile : ".#DRPEBX+fsrhoO@*!^2p".toCharArray()) {
                Color background = SwingRenderer.tileColor(tile);
                if (tile != '#' && contrast(Color.BLACK, background) < 4.5) throw new AssertionError("tile contrast: " + tile);
                if (contrast(new Color(0x304839), background) < 3 && tile != '#') throw new AssertionError("tile border contrast: " + tile);
                if (SwingRenderer.tileName(tile).equals("Tile")) throw new AssertionError("missing tile name: " + tile);
            }
            if (contrast(Color.WHITE, SwingRenderer.tileColor('#')) < 4.5) throw new AssertionError("editor wall contrast");
        });
        System.out.println("GuiRenderTest: PASS EDT, co-op render, 3 sizes, accessible tile names and measured text/border contrast");
    }
    private static double contrast(Color a, Color b) {
        double first = luminance(a), second = luminance(b);
        return (Math.max(first, second) + 0.05) / (Math.min(first, second) + 0.05);
    }
    private static double luminance(Color color) {
        double[] channels = {color.getRed() / 255.0, color.getGreen() / 255.0, color.getBlue() / 255.0};
        for (int i = 0; i < channels.length; i++) channels[i] = channels[i] <= 0.04045
                ? channels[i] / 12.92 : Math.pow((channels[i] + 0.055) / 1.055, 2.4);
        return 0.2126 * channels[0] + 0.7152 * channels[1] + 0.0722 * channels[2];
    }
}
