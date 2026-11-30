package nangor.gui;

import java.awt.Color;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

public final class MenuTransitionTest {
    private MenuTransitionTest() { }
    public static void main(String[] args) throws Exception {
        Files.createDirectories(Path.of("build/gui"));
        SwingUtilities.invokeAndWait(() -> {
            AtomicInteger changes = new AtomicInteger(); MenuTransition fade = new MenuTransition(changes::incrementAndGet);
            fade.setSize(420, 300); fade.begin(0); fade.begin(10);
            check(pixel(fade, Color.GREEN, "transition-start") == Color.GREEN.getRGB(), "no initial jump");
            fade.advance(200_000_000L);
            int dark = new Color(pixel(fade, Color.GREEN, "transition-out")).getGreen();
            check(dark > 0 && dark < 255 && changes.get() == 0, "intro darkens before switch");
            fade.advance(400_000_000L);
            check(changes.get() == 1 && pixel(fade, GameTheme.PAPER, "transition-black") == Color.BLACK.getRGB(), "switch only at full black");
            fade.advance(850_000_000L);
            int light = new Color(pixel(fade, GameTheme.PAPER, "transition-in")).getRed();
            check(light > 0 && light < GameTheme.PAPER.getRed() && fade.running(), "menu gradually brightens");
            KeyEvent key = new KeyEvent(fade, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_ENTER, '\n');
            fade.processKeyEvent(key); check(key.isConsumed(), "keyboard blocked during transition");
            MouseEvent mouse = new MouseEvent(fade, MouseEvent.MOUSE_PRESSED, 0, 0, 10, 10, 1, false);
            fade.processMouseEvent(mouse); check(mouse.isConsumed(), "mouse blocked during transition");
            fade.advance(1_300_000_000L); fade.advance(2_000_000_000L);
            check(!fade.running() && !fade.isVisible() && changes.get() == 1, "overlay removed and switch happens once");
            check(pixel(fade, GameTheme.PAPER, "transition-complete") == GameTheme.PAPER.getRGB(), "menu fully bright");
        });
        System.out.println("MenuTransitionTest: PASS fade out > black switch > fade in, no abrupt flash, input blocking, cleanup");
    }
    private static int pixel(MenuTransition fade, Color background, String name) {
        BufferedImage image = new BufferedImage(420, 300, BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics(); g.setColor(background); g.fillRect(0, 0, 420, 300); fade.paint(g); g.dispose();
        try { ImageIO.write(image, "png", Path.of("build/gui/" + name + ".png").toFile()); }
        catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
        return image.getRGB(210, 150);
    }
    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
