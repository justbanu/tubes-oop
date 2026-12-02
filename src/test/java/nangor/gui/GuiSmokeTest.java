package nangor.gui;

import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;
import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import nangor.core.GameCommand;
import nangor.core.GameEngine;
import nangor.core.GameState;
import nangor.core.MapDefinition;
import nangor.core.Position;
import nangor.core.Direction;
import nangor.core.BombType;

public final class GuiSmokeTest {
    private static GameWindow window;
    private GuiSmokeTest() { }
    public static void main(String[] args) throws Exception {
        MapDefinition map = MapDefinition.load(Path.of("config"));
        try {
            edt(() -> { window = new GameWindow(map, 17); window.setVisible(true); });
            edt(() -> {
                check(engine() == null, "intro does not start gameplay");
                check(((IntroScreen) field("intro")).isShowing(), "intro is the first card");
            });
            Thread.sleep(1700);
            edt(() -> {
                IntroScreen intro = (IntroScreen) field("intro");
                check(intro.button().isEnabled(), "real timer completes intro"); capture(window, "intro-window");
                Object binding = intro.getInputMap(JPanel.WHEN_IN_FOCUSED_WINDOW).get(KeyStroke.getKeyStroke("ENTER"));
                check(binding != null, "intro Enter binding");
                intro.getActionMap().get(binding).actionPerformed(new ActionEvent(intro, ActionEvent.ACTION_PERFORMED, binding.toString()));
                check(((MenuTransition) field("transition")).running() && intro.isShowing() && engine() == null,
                        "Enter starts fade before changing screens");
                check(window.getRootPane().getDefaultButton() == null, "no intro default button leaks into menu");
            });
            Thread.sleep(200); edt(() -> capture(window, "intro-to-menu-out"));
            Thread.sleep(450); edt(() -> capture(window, "menu-revealing"));
            Thread.sleep(800);
            edt(() -> {
                check(!((MenuTransition) field("transition")).running() && !window.getGlassPane().isVisible(), "menu fade completes and releases input");
                check(!((IntroScreen) field("intro")).isShowing() && engine() == null, "menu revealed without starting game");
            });
            edt(() -> {
                capture(window, "menu"); window.setSize(820, 760); window.validate(); capture(window, "menu-minimum");
                window.setSize(980, 880); window.validate(); click(window, "Dua pemain (co-op)");
                click(window, "Bomb Kick"); click(window, "Bomb Kick"); click(window, "Reset");
                var coOp = (javax.swing.JCheckBox) field("coop");
                check(coOp.getFont().getFamily().equals("Pixelify Sans") && coOp.getIcon() != null && coOp.getSelectedIcon() != null,
                        "menu has pixel font and PNG checkbox states");
            });
            dialog(() -> click(window, "Cara bermain"), dialog -> click(dialog, "OK"));
            editor();
            edt(() -> click(window, "Mulai permainan"));
            edt(() -> {
                if (engine().state() == GameState.PAUSED) click(window, "Lanjut (P)");
                check(engine().snapshot().players().size() == 2, "co-op start");
                key(KeyEvent.VK_D, false); key(KeyEvent.VK_UP, false);
            });
            Thread.sleep(350);
            edt(() -> {
                key(KeyEvent.VK_D, true); key(KeyEvent.VK_UP, true);
                check(!engine().snapshot().players().get(0).position().equals(new Position(1, 1)), "P1 held movement");
                check(!engine().snapshot().players().get(1).position().equals(new Position(1, 2)), "P2 simultaneous held movement");
            });
            List<Position> pausedPositions = new ArrayList<>();
            edt(() -> {
                key(KeyEvent.VK_S, false); key(KeyEvent.VK_DOWN, false);
                ((GameController) field("controller")).focusLost();
                check(engine().state() == GameState.PAUSED, "controller pauses on focus loss");
                pausedPositions.addAll(engine().snapshot().players().stream().map(p -> p.position()).toList());
                ((GameController) field("controller")).command(GameCommand.Action.PAUSE);
            });
            Thread.sleep(350);
            edt(() -> {
                check(engine().snapshot().players().stream().map(p -> p.position()).toList().equals(pausedPositions),
                        "controller discards held input on focus loss");
                key(KeyEvent.VK_SHIFT, false); key(KeyEvent.VK_SHIFT, true);
                key(KeyEvent.VK_CONTROL, false); key(KeyEvent.VK_CONTROL, true);
                check(engine().snapshot().players().stream().allMatch(p -> p.invulnerable()), "both shield bindings");
                for (int code : new int[]{KeyEvent.VK_1, KeyEvent.VK_3, KeyEvent.VK_J, KeyEvent.VK_L, KeyEvent.VK_Q, KeyEvent.VK_SLASH}) {
                    key(code, false); key(code, true);
                }
                key(KeyEvent.VK_2, false); key(KeyEvent.VK_2, true); key(KeyEvent.VK_K, false); key(KeyEvent.VK_K, true);
                key(KeyEvent.VK_SPACE, false); key(KeyEvent.VK_SPACE, true); key(KeyEvent.VK_ENTER, false); key(KeyEvent.VK_ENTER, true);
                check(engine().snapshot().bombs().size() == 2, "both plant bindings");
                key(KeyEvent.VK_P, false); key(KeyEvent.VK_P, false);
                check(engine().state() == GameState.PAUSED, "pause key auto-repeat ignored"); key(KeyEvent.VK_P, true);
                capture(window, "coop-paused"); click(window, "Ulangi");
                check(engine().snapshot().bombs().isEmpty(), "restart button");
                click(window, "Jeda (P)"); key(KeyEvent.VK_ESCAPE, false); key(KeyEvent.VK_ESCAPE, true);
                check(engine().state() == GameState.PLAYING, "Escape resumes");
                window.setSize(820, 760); window.validate(); capture(window, "coop-minimum");
                window.setSize(980, 880); window.validate();
            });
            dialog(() -> click(window, "Cara bermain"), dialog -> click(dialog, "OK"));
            edt(() -> { check(engine().state() == GameState.PAUSED, "help pauses game"); click(window, "Lanjut (P)"); click(window, "Menu"); });
            edt(() -> {
                click(window, "Dua pemain (co-op)"); click(window, "Mulai permainan");
                check(engine().snapshot().players().size() == 1, "single-player mode");
                AtomicLong clock = new AtomicLong(); GameEngine fixture = new GameEngine(map, new java.util.Random(17), clock::get);
                fixture.accept(GameCommand.Action.START); setField("engine", fixture); clock.set(300_000_000_000L);
                tick();
                check(engine().state() == GameState.LOSE, "timeout loss UI");
                capture(window, "lose"); click(window, "Ulangi"); check(engine().state() == GameState.PLAYING, "restart after loss");
                replayWin(map); capture(window, "win"); click(window, "Ulangi");
                check(engine().state() == GameState.PLAYING, "restart after campaign win");
                click(window, "Menu"); click(window, "Kembali");
                IntroScreen intro = (IntroScreen) field("intro"); check(intro.isShowing(), "menu returns to intro");
                long now = System.nanoTime(); intro.advance(now); intro.advance(now + 2_000_000_000L);
                click(window, "Keluar"); check(!window.isDisplayable(), "exit after returning to intro");
            });
            edt(() -> {
                window = new GameWindow(map, 17); window.setVisible(true);
                IntroScreen intro = (IntroScreen) field("intro"); long now = System.nanoTime();
                intro.advance(now); intro.advance(now + 2_000_000_000L);
                check(engine() == null, "exit intro does not create engine");
                click(window, "Keluar"); check(!window.isDisplayable(), "intro exit closes window");
            });
            edt(() -> check(!((javax.swing.Timer) field("timer")).isRunning(), "intro exit stops GUI timer"));
            System.out.println("GuiSmokeTest: PASS timed intro > native Enter > menu, help/editor/load/save/error/undo/apply, co-op and single-player, simultaneous key callbacks, shields/bombs, pause/restart/timeout/campaign WIN/menu/exit; screenshots in build/gui");
        } finally {
            edt(() -> { for (Window current : Window.getWindows()) current.dispose(); });
        }
    }
    private static void replayWin(MapDefinition map) {
        AtomicLong clock = new AtomicLong(); GameEngine fixture = new GameEngine(map, new java.util.Random(17), clock::get);
        try {
            for (String line : Files.readAllLines(Path.of("build/campaign-trace.txt"))) {
                String[] fields = line.split(" ", 2); clock.set(Long.parseLong(fields[0]) * 1_000_000L); fixture.pulse();
                String command = fields[1];
                if (command.startsWith("Move[")) fixture.accept(new GameCommand.Move(Direction.valueOf(command.substring(15, command.length() - 1))));
                else if (command.startsWith("Select[")) fixture.accept(new GameCommand.Select(BombType.valueOf(command.substring(12, command.length() - 1))));
                else fixture.accept(GameCommand.Action.valueOf(command));
            }
            check(fixture.state() == GameState.WIN, "real campaign replay wins in GUI");
            check(fixture.snapshot().player().lives() == 3 && fixture.snapshot().score() == 3260, "campaign replay matches original result");
            setField("engine", fixture); tick();
            check(find(window, JLabel.class, l -> l.getText() != null && l.getText().startsWith("WIN")).size() == 1, "WIN label");
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }
    private static void editor() throws Exception {
        SwingUtilities.invokeLater(() -> click(window, "Map Maker"));
        JDialog editor = waitDialog(d -> d.getTitle().equals("Map Maker"));
        edt(() -> {
            capture(editor, "editor");
            JComboBox<?> palette = find(editor, JComboBox.class, item -> true).get(0);
            palette.setSelectedIndex(12);
            JButton tile = find(editor, JButton.class, b -> b.getAccessibleContext().getAccessibleName().startsWith("Kolom 4, baris 2:")).get(0);
            tile.doClick(); click(editor, "Urungkan");
            check(tile.getAccessibleContext().getAccessibleName().endsWith("Jalan"), "editor undo");
            check(tile.getIcon() != null, "editor displays supplied PNG"); click(editor, "Validasi");
        });
        Path saved = Path.of("build/gui/editor-roundtrip.map").toAbsolutePath(); Files.deleteIfExists(saved);
        SwingUtilities.invokeLater(() -> click(editor, "Simpan map"));
        JDialog saveDialog = waitDialog(d -> !find(d, JFileChooser.class, item -> true).isEmpty());
        edt(() -> {
            JFileChooser chooser = find(saveDialog, JFileChooser.class, item -> true).get(0);
            chooser.setSelectedFile(saved.toFile()); chooser.approveSelection();
        });
        edt(() -> check(Files.exists(saved), "save dialog writes map"));
        String original = Files.readString(saved);
        edt(() -> {
            find(editor, JComboBox.class, item -> true).get(0).setSelectedIndex(12);
            find(editor, JButton.class, b -> b.getAccessibleContext().getAccessibleName().startsWith("Kolom 4, baris 2:")).get(0).doClick();
        });
        SwingUtilities.invokeLater(() -> click(editor, "Simpan map"));
        JDialog overwriteChooser = waitDialog(d -> !find(d, JFileChooser.class, item -> true).isEmpty());
        edt(() -> {
            JFileChooser chooser = find(overwriteChooser, JFileChooser.class, item -> true).get(0);
            chooser.setSelectedFile(saved.toFile()); chooser.approveSelection();
        });
        JDialog overwrite = waitDialog(d -> !find(d, javax.swing.JOptionPane.class, item -> item.getOptionType() == javax.swing.JOptionPane.YES_NO_OPTION).isEmpty());
        edt(() -> find(overwrite, javax.swing.JOptionPane.class, item -> true).get(0).setValue(javax.swing.JOptionPane.NO_OPTION));
        check(Files.readString(saved).equals(original), "editor controller respects overwrite cancellation");
        edt(() -> click(editor, "Urungkan"));
        SwingUtilities.invokeLater(() -> click(editor, "Muat map"));
        JDialog loadDialog = waitDialog(d -> !find(d, JFileChooser.class, item -> true).isEmpty());
        edt(() -> {
            JFileChooser chooser = find(loadDialog, JFileChooser.class, item -> true).get(0);
            chooser.setSelectedFile(saved.toFile()); chooser.approveSelection();
        });
        edt(() -> {
            JComboBox<?> palette = find(editor, JComboBox.class, item -> true).get(0); palette.setSelectedIndex(0);
            find(editor, JButton.class, b -> b.getAccessibleContext().getAccessibleName().startsWith("Kolom 2, baris 2:")).get(0).doClick();
        });
        SwingUtilities.invokeLater(() -> click(editor, "Tutup"));
        JDialog discard = waitDialog(d -> !find(d, javax.swing.JOptionPane.class, item -> item.getOptionType() == javax.swing.JOptionPane.YES_NO_OPTION).isEmpty());
        edt(() -> find(discard, javax.swing.JOptionPane.class, item -> true).get(0).setValue(javax.swing.JOptionPane.NO_OPTION));
        edt(() -> check(editor.isShowing(), "editor controller keeps unsaved draft when discard is cancelled"));
        dialog(() -> click(editor, "Validasi"), dialog -> click(dialog, "OK"));
        edt(() -> { click(editor, "Urungkan"); click(editor, "Pakai map"); });
        edt(() -> check(find(window, JLabel.class, l -> "Map: kreasi pemain".equals(l.getText())).size() == 1, "apply custom map"));
        SwingUtilities.invokeLater(() -> click(window, "Map Maker"));
        JDialog reopened = waitDialog(d -> d.getTitle().equals("Map Maker"));
        edt(() -> click(reopened, "Tutup"));
    }
    private static void dialog(Runnable open, java.util.function.Consumer<JDialog> action) throws Exception {
        SwingUtilities.invokeLater(open);
        JDialog dialog = waitDialog(d -> !find(d, JButton.class, b -> "OK".equals(b.getText())).isEmpty());
        edt(() -> action.accept(dialog));
    }
    private static JDialog waitDialog(Predicate<JDialog> predicate) throws Exception {
        for (int i = 0; i < 100; i++) {
            JDialog[] found = new JDialog[1];
            edt(() -> { for (Window candidate : Window.getWindows())
                if (candidate instanceof JDialog dialog && dialog.isShowing() && predicate.test(dialog)) found[0] = dialog; });
            if (found[0] != null) return found[0]; Thread.sleep(50);
        }
        throw new AssertionError("dialog did not open");
    }
    private static void key(int code, boolean released) {
        JPanel panel = (JPanel) field("game"); Object name = panel.getInputMap(JPanel.WHEN_IN_FOCUSED_WINDOW).get(KeyStroke.getKeyStroke(code, 0, released));
        panel.getActionMap().get(name).actionPerformed(new ActionEvent(panel, ActionEvent.ACTION_PERFORMED, name.toString()));
    }
    private static void tick() {
        javax.swing.Timer timer = (javax.swing.Timer) field("timer");
        for (var listener : timer.getActionListeners()) listener.actionPerformed(new ActionEvent(window, 0, "test-frame"));
    }
    private static GameEngine engine() { return (GameEngine) field("engine"); }
    private static Object field(String name) {
        try {
            Object owner = name.equals("engine") || name.equals("timer") ? field("controller") : window;
            Field field = owner.getClass().getDeclaredField(name); field.setAccessible(true); return field.get(owner);
        }
        catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }
    private static void setField(String name, Object value) {
        try {
            Object owner = field("controller");
            Field field = owner.getClass().getDeclaredField(name); field.setAccessible(true); field.set(owner, value);
        }
        catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }
    private static void click(Container root, String label) {
        List<AbstractButton> buttons = find(root, AbstractButton.class, b -> label.equals(b.getText()) && b.isShowing());
        check(!buttons.isEmpty() && buttons.get(0).isEnabled(), "enabled button: " + label); buttons.get(0).doClick();
    }
    private static <T extends Component> List<T> find(Container root, Class<T> type, Predicate<T> predicate) {
        List<T> results = new ArrayList<>();
        for (Component child : root.getComponents()) {
            if (type.isInstance(child) && predicate.test(type.cast(child))) results.add(type.cast(child));
            if (child instanceof Container container) results.addAll(find(container, type, predicate));
        }
        return results;
    }
    private static void capture(Container root, String name) {
        try {
            BufferedImage image = new BufferedImage(root.getWidth(), root.getHeight(), BufferedImage.TYPE_INT_RGB);
            var graphics = image.createGraphics(); root.printAll(graphics); graphics.dispose();
            Files.createDirectories(Path.of("build/gui")); ImageIO.write(image, "png", Path.of("build/gui/" + name + ".png").toFile());
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }
    private static void edt(Runnable action) throws Exception { SwingUtilities.invokeAndWait(action); }
    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
