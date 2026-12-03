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
                double cell = Math.min(size[0] / 14.0, size[1] / 10.0);
                int top = (int) ((size[1] - cell * 10) / 2);
                if (image.getRGB(size[0] / 2, top + (int) (cell / 2)) == Theme.BG.getRGB())
                    throw new AssertionError("arena wall missing at " + size[0]);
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
            animation(map);
            renderingWork(map);
            gallery();
            menuStyle();
            editorTiles();
        });
        System.out.println("GuiRenderTest: PASS preserved menu assets, procedural co-op arena at 3 sizes, shield/effects, interpolation/pause/reset, HUD and measured text contrast");
    }
    private static void editorTiles() {
        String palette = ".#DRPEBX+fsrh";
        BufferedImage gallery = new BufferedImage(palette.length() * 56, 56, BufferedImage.TYPE_INT_ARGB);
        var graphics = gallery.createGraphics();
        try {
            for (int i = 0; i < palette.length(); i++) {
                var icon = MapEditor.tileIcon(palette.charAt(i), 56, i, 0);
                icon.paintIcon(null, graphics, i * 56, 0);
                if ((gallery.getRGB(i * 56 + 2, 2) >>> 24) == 0)
                    throw new AssertionError("editor tile needs terrain background: " + palette.charAt(i));
            }
        } finally { graphics.dispose(); }
        save(gallery, "editor-palette");
        if (gallery.getRGB(28, 28) == gallery.getRGB(56 + 28, 28))
            throw new AssertionError("editor floor and wall must be distinct");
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
                new GameSnapshot.BombView(new Position(3, 3), BombType.NORMAL, 1, false, 100, false),
                new GameSnapshot.BombView(new Position(3, 1), BombType.PUMPED, 3, true, 101, false),
                new GameSnapshot.BombView(new Position(7, 1), BombType.REMOTE, 1, true, 102, true)),
                flames, Set.of(new Position(5, 3)), Set.of(new Position(7, 3)), 0, 0, 300, "Effects fixture",
                base.bossStage(), base.bossAttack(), base.bossPhase(), false, List.of(shielded, base.players().get(1)), base.terrain());
        SwingRenderer renderer = new SwingRenderer(); renderer.render(base); renderer.render(sample); renderer.setSize(756, 540);
        if (((Particles) value(renderer, "particles")).count() != 16) throw new AssertionError("one burst per bomb, not per flame tile");
        renderer.render(sample);
        if (((Particles) value(renderer, "particles")).count() != 16) throw new AssertionError("repeated snapshot duplicated particles");
        BufferedImage image = new BufferedImage(756, 540, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics(); renderer.paint(g); g.dispose(); save(image, "effects");
        renderer.resetAnimation();
        if (((Particles) value(renderer, "particles")).count() != 0) throw new AssertionError("restart retained particles");
    }
    private static void renderingWork(MapDefinition map) {
        var clock = new java.util.concurrent.atomic.AtomicLong();
        GameEngine engine = new GameEngine(map, new Random(17), clock::get); engine.accept(GameCommand.Action.START);
        SwingRenderer renderer = new SwingRenderer(); renderer.setSize(784, 560); renderer.render(engine.snapshot());
        paintArena(renderer); Object cached = value(renderer, "terrainCache");
        engine.accept(new GameCommand.Move(nangor.core.Direction.DOWN)); renderer.render(engine.snapshot()); paintArena(renderer);
        if (value(renderer, "terrainCache") != cached) throw new AssertionError("movement rebuilt static terrain");
        renderer.setSize(980, 700); paintArena(renderer);
        if (value(renderer, "terrainCache") == cached) throw new AssertionError("resize retained wrong terrain resolution");
        cached = value(renderer, "terrainCache");
        GameSnapshot base = engine.snapshot();
        var terrain = new java.util.ArrayList<>(base.terrain()); terrain.set(1, terrain.get(1).replace('D', '.'));
        GameSnapshot changed = new GameSnapshot(base.state(), base.board(), base.player(), base.enemies(), base.bombs(),
                base.explosions(), base.warning(), base.attack(), base.score(), base.elapsedMillis(), base.secondsLeft(),
                base.message(), base.bossStage(), base.bossAttack(), base.bossPhase(), base.vulnerable(), base.players(), terrain);
        renderer.render(changed); paintArena(renderer);
        if (value(renderer, "terrainCache") == cached) throw new AssertionError("destroyed crate retained stale terrain");
        var hud = new GameplayHud((player, delta) -> { }, () -> { });
        clock.set(50_000_000L); engine.pulse(); hud.render(engine.snapshot());
        var original = javax.swing.RepaintManager.currentManager(hud); int[] work = {0};
        javax.swing.RepaintManager.setCurrentManager(new javax.swing.RepaintManager() {
            @Override public void addDirtyRegion(javax.swing.JComponent component, int x, int y, int width, int height) {
                if (component == hud || SwingUtilities.isDescendingFrom(component, hud)) work[0]++;
                super.addDirtyRegion(component, x, y, width, height);
            }
            @Override public void addInvalidComponent(javax.swing.JComponent component) {
                if (component == hud || SwingUtilities.isDescendingFrom(component, hud)) work[0]++;
                super.addInvalidComponent(component);
            }
        });
        try {
            clock.set(100_000_000L); engine.pulse(); hud.render(engine.snapshot());
            if (work[0] != 0) throw new AssertionError("unchanged HUD requested paint/layout: " + work[0]);
            clock.set(1_050_000_000L); engine.pulse(); hud.render(engine.snapshot());
            if (work[0] == 0) throw new AssertionError("timer change did not update HUD");
        } finally { javax.swing.RepaintManager.setCurrentManager(original); }
    }
    private static void paintArena(SwingRenderer renderer) {
        BufferedImage image = new BufferedImage(renderer.getWidth(), renderer.getHeight(), BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics(); try { renderer.paint(g); } finally { g.dispose(); }
    }
    private static void animation(MapDefinition map) {
        java.util.concurrent.atomic.AtomicLong clock = new java.util.concurrent.atomic.AtomicLong();
        GameEngine engine = new GameEngine(map, new Random(17), clock::get);
        engine.accept(GameCommand.Action.START);
        SwingRenderer renderer = new SwingRenderer(); renderer.render(engine.snapshot()); renderer.advance(1_000_000_000L);
        Position start = engine.snapshot().player().position();
        engine.accept(new GameCommand.Move(nangor.core.Direction.RIGHT)); renderer.render(engine.snapshot());
        Position target = engine.snapshot().player().position();
        if (target.equals(start)) throw new AssertionError("movement fixture");
        renderer.advance(1_020_000_000L);
        double displayed = displayed(renderer, "p0").x;
        if (displayed <= start.x() || displayed >= target.x()) throw new AssertionError("movement must interpolate");
        if (!engine.snapshot().player().position().equals(target)) throw new AssertionError("animation changed domain position");
        engine.accept(GameCommand.Action.PAUSE); renderer.render(engine.snapshot());
        double pausedTime = (double) value(renderer, "time"); renderer.advance(2_000_000_000L);
        if (displayed(renderer, "p0").x != displayed) throw new AssertionError("pause moved visual position");
        if ((double) value(renderer, "time") != pausedTime) throw new AssertionError("pause advanced effects clock");
        engine.accept(GameCommand.Action.PAUSE); renderer.render(engine.snapshot()); renderer.advance(2_020_000_000L);
        if (displayed(renderer, "p0").x <= displayed) throw new AssertionError("resume did not animate");
        engine.accept(GameCommand.Action.PAUSE); engine.accept(GameCommand.Action.RESTART);
        renderer.resetAnimation(); renderer.render(engine.snapshot());
        if (displayed(renderer, "p0").x != start.x()) throw new AssertionError("restart retained interpolation");
        GameSnapshot beforeBomb = engine.snapshot(); engine.accept(GameCommand.Action.PLACE);
        GameSnapshot planted = engine.snapshot(); var bomb = planted.bombs().get(0);
        if (planted.terrain().get(start.y()).charAt(start.x()) != '.'
                || planted.board().get(start.y()).charAt(start.x()) == '.') throw new AssertionError("terrain/entity layers");
        if (engine.snapshot().bombs().get(0).id() != bomb.id() || bomb.sliding()) throw new AssertionError("stable bomb identity");
        if (!beforeBomb.bombs().isEmpty()) throw new AssertionError("snapshot mutated");
        try { planted.terrain().clear(); throw new AssertionError("mutable terrain snapshot"); }
        catch (UnsupportedOperationException expected) { }
        var hud = new GameplayHud((player, delta) -> { }, () -> { }); hud.setSize(784, 120); hud.render(engine.snapshot());
        hud.doLayout();
        BufferedImage image = new BufferedImage(784, 158, BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics(); hud.paint(graphics); graphics.dispose(); save(image, "hud");
        if (!hud.getAccessibleContext().getAccessibleDescription().contains("perisai")) throw new AssertionError("accessible shield status");
        if (contrast(Theme.TEXT, Theme.PANEL) < 4.5 || contrast(Theme.GOLD, Theme.PANEL) < 4.5
                || contrast(Theme.BLUE, Theme.PANEL) < 4.5 || contrast(Theme.CYAN, Theme.PANEL) < 4.5)
            throw new AssertionError("gameplay text contrast");
    }
    private static java.awt.geom.Point2D.Double displayed(SwingRenderer renderer, String key) {
        return (java.awt.geom.Point2D.Double) ((java.util.Map<?, ?>) value(renderer, "shown")).get(key);
    }
    private static Object value(SwingRenderer renderer, String name) {
        try {
            var field = SwingRenderer.class.getDeclaredField(name); field.setAccessible(true); return field.get(renderer);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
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
