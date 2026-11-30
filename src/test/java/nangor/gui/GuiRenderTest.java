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
import nangor.core.GameSnapshot;
import nangor.core.Position;
import nangor.core.BombType;
import java.util.List;
import java.util.Set;

public final class GuiRenderTest {
    private GuiRenderTest() { }
    public static void main(String[] args) throws Exception {
        MapDefinition map = MapDefinition.load(Path.of("config"));
        GameAssets.preload();
        if (GameAssets.NAMES.size() != 31) throw new AssertionError("expected all 31 supplied PNGs");
        for (String name : GameAssets.NAMES) {
            if (!GameAssets.class.getResource("/assets/" + name + ".png").toString().startsWith("jar:"))
                throw new AssertionError("asset must load from packaged JAR: " + name);
            BufferedImage image = GameAssets.image(name);
            if (image.getWidth() <= 0 || image.getHeight() <= 0) throw new AssertionError("empty asset: " + name);
            if (!name.equals("logo") && !name.endsWith("-background") && !name.equals("intro-button")
                    && !name.startsWith("menu-") && Math.max(image.getWidth(), image.getHeight()) > 256)
                throw new AssertionError("unbounded sprite cache: " + name);
            if (image != GameAssets.image(name)) throw new AssertionError("asset not cached: " + name);
        }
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
                BufferedImage wall = new BufferedImage(cell, cell, BufferedImage.TYPE_INT_ARGB);
                Graphics2D wallGraphics = wall.createGraphics(); GameAssets.draw(wallGraphics, "wall", 0, 0, cell, cell); wallGraphics.dispose();
                if (image.getRGB(left + cell / 2, top + cell / 2) != wall.getRGB(cell / 2, cell / 2))
                    throw new AssertionError("arena wall paint at " + size[0]);
                if (size[0] == 756) {
                    try {
                        Files.createDirectories(Path.of("build/gui"));
                        ImageIO.write(image, "png", Path.of("build/gui/arena.png").toFile());
                    } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
                }
            }
            for (char tile : ".#DRPEBX+fsrhoO@*!^2p".toCharArray()) {
                if (SwingRenderer.tileName(tile).equals("Tile")) throw new AssertionError("missing tile name: " + tile);
                GameAssets.image(GameAssets.tile(tile));
            }
            if (contrast(GameTheme.INK, GameTheme.PAPER) < 4.5 || contrast(GameTheme.PAPER, GameTheme.FOREST) < 4.5
                    || contrast(GameTheme.INK, GameTheme.PAPER.darker()) < 4.5)
                throw new AssertionError("menu/HUD/button/focus contrast");
            effects(engine.snapshot());
            gallery();
            menuStyle();
        });
        System.out.println("GuiRenderTest: PASS 31 PNGs from JAR, bounded cache, crop/scale, co-op render at 3 sizes, explosion orientation, shield/effect layers and measured UI contrast");
    }
    private static void menuStyle() {
        var button = GameTheme.woodenButton("Mulai permainan", () -> { });
        button.setFont(GameAssets.font(24f)); button.setSize(360, 80);
        for (boolean hover : new boolean[]{false, true}) {
            button.getModel().setRollover(hover);
            BufferedImage frame = new BufferedImage(360, 80, BufferedImage.TYPE_INT_ARGB);
            var frameGraphics = frame.createGraphics(); button.paint(frameGraphics); frameGraphics.dispose();
            save(frame, hover ? "menu-button-hover" : "menu-button-normal");
            BufferedImage art = new BufferedImage(360, 80, BufferedImage.TYPE_INT_ARGB);
            var g = art.createGraphics(); GameAssets.draw(g, hover ? "menu-button-hover" : "intro-button", 0, 0, 360, 76); g.dispose();
            var metrics = button.getFontMetrics(button.getFont());
            int width = metrics.stringWidth(button.getText()), baseline = (80 + metrics.getAscent() - metrics.getDescent()) / 2;
            double minimum = 21;
            for (int y = baseline - metrics.getAscent(); y <= baseline; y++)
                for (int x = (360 - width) / 2; x < (360 + width) / 2; x++)
                    minimum = Math.min(minimum, contrast(hover ? Color.WHITE : button.getForeground(), new Color(art.getRGB(x, y))));
            if (minimum < 4.5) throw new AssertionError("wooden button contrast hover=" + hover + ": " + minimum);
        }
        BufferedImage panel = new BufferedImage(360, 220, BufferedImage.TYPE_INT_ARGB);
        var g = panel.createGraphics(); GameAssets.draw(g, "menu-settings-panel", 0, 0, 360, 220); g.dispose();
        for (int y = 35; y < 180; y++) for (int x = 45; x < 315; x++)
            if (contrast(GameTheme.PAPER, new Color(panel.getRGB(x, y))) < 4.5) throw new AssertionError("settings text contrast");
    }
    private static void effects(GameSnapshot base) {
        Set<Position> flames = Set.of(new Position(3, 3), new Position(2, 3), new Position(4, 3), new Position(3, 2), new Position(3, 4));
        var player = base.player();
        var shielded = new GameSnapshot.PlayerView(player.position(), 3, 1, 0, 1, 1, BombType.NORMAL, false, true, 12000);
        GameSnapshot sample = new GameSnapshot(base.state(), base.board(), shielded, base.enemies(), List.of(
                new GameSnapshot.BombView(new Position(3, 3), BombType.NORMAL, 1, false),
                new GameSnapshot.BombView(new Position(3, 1), BombType.PUMPED, 3, true),
                new GameSnapshot.BombView(new Position(7, 1), BombType.REMOTE, 1, true)),
                flames, Set.of(new Position(5, 3)), Set.of(new Position(7, 3)), 0, 0, 300, "Effects fixture",
                base.bossStage(), base.bossAttack(), base.bossPhase(), false, List.of(shielded, base.players().get(1)));
        if (!SwingRenderer.explosionArt(sample, new Position(3, 3)).equals("explosion-center")
                || !SwingRenderer.explosionArt(sample, new Position(2, 3)).equals("explosion-horizontal")
                || !SwingRenderer.explosionArt(sample, new Position(3, 2)).equals("explosion-vertical"))
            throw new AssertionError("explosion orientation");
        SwingRenderer renderer = new SwingRenderer(); renderer.render(sample); renderer.setSize(756, 540);
        BufferedImage image = new BufferedImage(756, 540, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics(); renderer.paint(g); g.dispose(); save(image, "effects");
    }
    private static void gallery() {
        BufferedImage image = new BufferedImage(800, ((GameAssets.NAMES.size() + 4) / 5) * 150, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setColor(GameTheme.PAPER); g.fillRect(0, 0, image.getWidth(), image.getHeight());
            for (int i = 0; i < GameAssets.NAMES.size(); i++) {
                int x = (i % 5) * 160, y = (i / 5) * 150; String name = GameAssets.NAMES.get(i);
                GameAssets.draw(g, name, x + 16, y + 6, 128, 112);
                g.setColor(GameTheme.INK); g.drawString(name, x + 5, y + 138);
            }
        } finally { g.dispose(); }
        save(image, "asset-gallery");
    }
    private static void save(BufferedImage image, String name) {
        try { ImageIO.write(image, "png", Path.of("build/gui/" + name + ".png").toFile()); }
        catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }
    static double contrast(Color a, Color b) {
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
