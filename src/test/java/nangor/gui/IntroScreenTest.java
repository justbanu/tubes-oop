package nangor.gui;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

public final class IntroScreenTest {
    private IntroScreenTest() { }
    public static void main(String[] args) throws Exception {
        GameAssets.preload(); Files.createDirectories(Path.of("build/gui"));
        SwingUtilities.invokeAndWait(() -> {
            AtomicInteger clicks = new AtomicInteger(), exits = new AtomicInteger();
            IntroScreen intro = new IntroScreen(clicks::incrementAndGet, exits::incrementAndGet);
            intro.setSize(1100, 792); intro.advance(0); intro.doLayout();
            BufferedImage black = render(intro, "intro-black");
            check(black.getRGB(550, 100) == Color.BLACK.getRGB(), "starts black");
            check(!intro.button().isEnabled() && !intro.button().isVisible(), "button initially hidden and disabled");
            intro.button().doClick(); check(clicks.get() == 0, "early click ignored");
            intro.exitButton().doClick(); check(exits.get() == 0, "early exit ignored");
            intro.advance(600_000_000L); intro.doLayout(); BufferedImage halfway = render(intro, "intro-halfway");
            check(!intro.button().isEnabled(), "fade does not enable button early");
            intro.advance(1_000_000_000L); intro.doLayout();
            check(intro.button().isVisible() && !intro.button().isEnabled(), "button fades in before activation");
            intro.advance(1_500_000_000L); intro.doLayout(); BufferedImage ready = render(intro, "intro-ready");
            check(intro.button().isEnabled(), "button enabled at 1.5 seconds");
            check(intro.exitButton().isEnabled(), "exit enabled with start");
            var logo = (javax.swing.JLabel) intro.getComponent(0);
            check(logo.getIcon() != null && logo.getAccessibleContext().getAccessibleName().equals("Nangor Blast"), "logo PNG displayed");
            check(logo.getY() + logo.getHeight() <= intro.button().getY(), "logo above start");
            check(intro.button().getY() + intro.button().getHeight() < intro.exitButton().getY(), "exit below start");
            check(intro.exitButton().getFont().equals(intro.button().getFont())
                    && intro.exitButton().getPreferredSize().equals(intro.button().getPreferredSize()), "matching wooden button style");
            int middle = halfway.getRGB(550, 100) & 0x00FFFFFF, end = ready.getRGB(550, 100) & 0x00FFFFFF;
            check(middle > 0 && end > middle, "background progressively revealed");
            check(new Color(ready.getRGB(550, 100)).getGreen() < 100, "garden stays dark after fade");
            check(intro.button().getText().equals("Mulai Permainan"), "Java button label");
            check(intro.button().getFont().getFamily().equals("Pixelify Sans"), "bundled Pixelify Sans font used");
            check(GameAssets.class.getResource("/assets/font/PixelifySans-Regular.ttf").toString().startsWith("jar:"), "font loaded from JAR");
            check(GameAssets.class.getResource("/assets/font/OFL.txt") != null, "font license bundled");
            check(intro.button().getFont().canDisplayUpTo(intro.button().getText()) == -1, "font covers entire label");
            BufferedImage board = new BufferedImage(440, 100, BufferedImage.TYPE_INT_ARGB);
            var graphics = board.createGraphics(); GameAssets.draw(graphics, "intro-button", 0, 0, 440, 96); graphics.dispose();
            var metrics = intro.button().getFontMetrics(intro.button().getFont());
            int textWidth = metrics.stringWidth(intro.button().getText()), baseline = (100 + metrics.getAscent() - metrics.getDescent()) / 2;
            for (int y = baseline - metrics.getAscent(); y <= baseline; y++)
                for (int x = (440 - textWidth) / 2; x < (440 + textWidth) / 2; x++)
                    check(GuiRenderTest.contrast(intro.button().getForeground(), new Color(board.getRGB(x, y))) >= 4.5,
                            "button label contrast over PNG");
            intro.setSize(820, 732); intro.doLayout(); render(intro, "intro-minimum");
            check(intro.button().getX() >= 0 && intro.button().getX() + intro.button().getWidth() <= intro.getWidth(), "button fits minimum window");
            intro.setSize(1600, 850); intro.doLayout(); render(intro, "intro-wide");
            intro.button().getModel().setRollover(true); render(intro, "intro-hover");
            intro.button().doClick(); check(clicks.get() == 1, "mouse click invokes continue");
            check(exits.get() == 0, "start does not exit");
            IntroScreen exitIntro = new IntroScreen(clicks::incrementAndGet, exits::incrementAndGet);
            exitIntro.advance(0); exitIntro.advance(1_500_000_000L); exitIntro.exitButton().doClick();
            check(exits.get() == 1 && clicks.get() == 1, "exit invokes close without starting game");
        });
        System.out.println("IntroScreenTest: PASS black start, timed background/button fades, no early input, persistent darkness, click, resize, PNG render");
    }
    private static BufferedImage render(IntroScreen intro, String name) {
        BufferedImage image = new BufferedImage(intro.getWidth(), intro.getHeight(), BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics(); intro.paint(g); g.dispose();
        try { ImageIO.write(image, "png", Path.of("build/gui/" + name + ".png").toFile()); }
        catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
        return image;
    }
    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
