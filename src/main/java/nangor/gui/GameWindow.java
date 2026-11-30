package nangor.gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import nangor.core.BombType;
import nangor.core.Direction;
import nangor.core.GameCommand;
import nangor.core.GameEngine;
import nangor.core.GameSnapshot;
import nangor.core.GameState;
import nangor.core.MapDefinition;

@SuppressWarnings("serial")
public final class GameWindow extends JFrame {
    private final MapDefinition original;
    private MapDefinition map;
    private final long seed;
    private GameEngine engine;
    private final CardLayout cards = new CardLayout();
    private final JPanel screens = new JPanel(cards);
    private final JPanel game = new JPanel(new BorderLayout(8, 8));
    private final SwingRenderer arena = new SwingRenderer();
    private final JCheckBox coop = new JCheckBox("Dua pemain (co-op)");
    private final JCheckBox kick = new JCheckBox("Bomb Kick", true);
    private final JLabel mapLabel = new JLabel("Map: Green Garden asli");
    private final JLabel score = new JLabel(" ");
    private final JLabel boss = new JLabel(" ");
    private final JLabel[] playerLabels = { new JLabel(" "), new JLabel(" ") };
    private final JLabel message = new JLabel(" ");
    private final JButton pause = new JButton("Jeda (P)");
    private final JButton restart = new JButton("Ulangi");
    private final Set<Integer> held = new HashSet<>();
    private final Set<Integer> pressed = new HashSet<>();
    private final Timer timer;

    public GameWindow(MapDefinition map, long seed) {
        super("Nangor Blast: Green Garden");
        if (!SwingUtilities.isEventDispatchThread()) throw new IllegalStateException("GUI harus dibuat pada EDT");
        this.original = map; this.map = map; this.seed = seed;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        screens.add(menu(), "menu"); screens.add(game(), "game"); setContentPane(screens);
        bindKeys();
        timer = new Timer(20, event -> frame()); timer.start();
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent event) { timer.stop(); held.clear(); pressed.clear(); }
        });
        addWindowFocusListener(new WindowAdapter() {
            @Override public void windowLostFocus(WindowEvent event) {
                held.clear(); pressed.clear();
                if (engine != null && engine.state() == GameState.PLAYING) command(GameCommand.Action.PAUSE);
            }
        });
        setMinimumSize(new Dimension(820, 760)); setSize(980, 880); setLocationByPlatform(true);
    }

    public void setModes(boolean cooperative, boolean bombKick) {
        coop.setSelected(cooperative); kick.setSelected(bombKick);
    }

    private JPanel menu() {
        JPanel outer = new JPanel(new java.awt.GridBagLayout());
        JPanel content = new JPanel(); content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        JLabel title = new JLabel("Nangor Blast"); title.setFont(title.getFont().deriveFont(Font.BOLD, 36f));
        content.add(title); content.add(new JLabel("Green Garden / Draco")); content.add(Box.createVerticalStrut(24));
        content.add(new JLabel("Kalahkan lima enemy dan Draco, lalu capai X sebelum 300 detik."));
        content.add(Box.createVerticalStrut(16)); content.add(mapLabel); content.add(coop); content.add(kick);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 12));
        button(actions, "Mulai permainan", this::start);
        button(actions, "Map Maker", () -> new MapEditor(this, this.map, chosen -> {
            this.map = chosen; mapLabel.setText("Map: kreasi pemain");
        }).setVisible(true));
        button(actions, "Map asli", () -> { this.map = original; mapLabel.setText("Map: Green Garden asli"); });
        content.add(actions);
        JPanel more = new JPanel(new FlowLayout(FlowLayout.LEFT));
        button(more, "Cara bermain", this::help); button(more, "Keluar", this::dispose); content.add(more);
        content.add(new JLabel("Perisai aktif: kebal 2 detik, dapat dipakai lagi setelah 12 detik."));
        for (java.awt.Component component : content.getComponents())
            if (component instanceof javax.swing.JComponent child) child.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        outer.add(content); return outer;
    }

    private JPanel game() {
        game.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        JPanel hud = new JPanel(); hud.setLayout(new BoxLayout(hud, BoxLayout.Y_AXIS));
        score.setFont(score.getFont().deriveFont(Font.BOLD, 20f)); hud.add(score); hud.add(boss);
        for (JLabel label : playerLabels) hud.add(label);
        game.add(hud, BorderLayout.NORTH); game.add(arena, BorderLayout.CENTER);
        JPanel footer = new JPanel(); footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.add(message);
        footer.add(new JLabel("P1: WASD / Spasi bomb / 1,2,3 jenis / Q remote / Shift perisai"));
        footer.add(new JLabel("P2: Panah / Enter bomb / J,K,L jenis / / remote / Ctrl perisai"));
        footer.add(new JLabel("# dinding | D rapuh | R reinforced | E enemy | B Draco | X exit | ! warning | * ledakan"));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pause.addActionListener(event -> { command(GameCommand.Action.PAUSE); arena.requestFocusInWindow(); }); actions.add(pause);
        restart.addActionListener(event -> { held.clear(); command(GameCommand.Action.RESTART); arena.requestFocusInWindow(); }); actions.add(restart);
        button(actions, "Menu", this::back); button(actions, "Cara bermain", this::help);
        footer.add(actions);
        for (java.awt.Component component : footer.getComponents())
            if (component instanceof javax.swing.JComponent child) child.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        game.add(footer, BorderLayout.SOUTH); return game;
    }

    private void start() {
        held.clear(); pressed.clear(); engine = new GameEngine(map, new Random(seed), System::nanoTime);
        try {
            engine.configure(coop.isSelected(), kick.isSelected()); engine.accept(GameCommand.Action.START);
            cards.show(screens, "game"); update(); arena.requestFocusInWindow();
        } catch (IllegalArgumentException e) {
            engine = null; JOptionPane.showMessageDialog(this, e.getMessage(), "Map tidak mendukung mode ini", JOptionPane.ERROR_MESSAGE);
        }
    }
    private void back() {
        held.clear(); pressed.clear();
        if (engine != null) {
            if (engine.state() == GameState.PLAYING) engine.accept(GameCommand.Action.PAUSE);
            engine.accept(GameCommand.Action.BACK);
        }
        cards.show(screens, "menu");
    }
    private void command(GameCommand command) {
        if (engine == null) return;
        engine.pulse(); engine.accept(command);
        if (engine.state() != GameState.PLAYING) held.clear();
        update();
    }
    private void frame() {
        if (engine == null || engine.state() == GameState.MENU) return;
        engine.pulse();
        if (engine.state() == GameState.PLAYING) {
            moveHeld(0, new int[]{KeyEvent.VK_W, KeyEvent.VK_D, KeyEvent.VK_S, KeyEvent.VK_A});
            if (coop.isSelected()) moveHeld(1, new int[]{KeyEvent.VK_UP, KeyEvent.VK_RIGHT, KeyEvent.VK_DOWN, KeyEvent.VK_LEFT});
        }
        update();
    }
    private void moveHeld(int player, int[] keys) {
        Direction[] directions = {Direction.UP, Direction.RIGHT, Direction.DOWN, Direction.LEFT};
        for (int i = 0; i < keys.length; i++) if (held.contains(keys[i])) {
            engine.accept(new GameCommand.ForPlayer(player, new GameCommand.Move(directions[i]))); break;
        }
    }
    private void update() {
        GameSnapshot snapshot = engine.snapshot(); arena.render(snapshot);
        score.setText(snapshot.state() + "    Skor " + snapshot.score() + "    Waktu " + snapshot.secondsLeft() + " s");
        int health = snapshot.enemies().stream().filter(e -> e.kind().equals("DRACO")).mapToInt(GameSnapshot.EnemyView::health).sum();
        boss.setText("Draco " + health + "/8 | Fase " + snapshot.bossPhase() + " | " + snapshot.bossStage()
                + (snapshot.vulnerable() ? " | RENTAN" : ""));
        for (int i = 0; i < playerLabels.length; i++) {
            playerLabels[i].setVisible(i < snapshot.players().size());
            if (i >= snapshot.players().size()) continue;
            var p = snapshot.players().get(i);
            playerLabels[i].setText("P" + (i + 1) + " | Nyawa " + p.lives() + " | " + p.selected() + " " + p.occupiedSlots() + "/" + p.capacity()
                    + " | Api " + p.range() + " | Speed " + p.speed() + "x | Remote " + (p.remote() ? "siap" : "terkunci")
                    + " | Perisai " + (p.shieldCooldownMillis() == 0 ? "siap" : ((p.shieldCooldownMillis() + 999) / 1000) + " s"));
        }
        message.setText(snapshot.message());
        pause.setEnabled(snapshot.state() == GameState.PLAYING || snapshot.state() == GameState.PAUSED);
        pause.setText(snapshot.state() == GameState.PAUSED ? "Lanjut (P)" : "Jeda (P)");
        restart.setEnabled(snapshot.state() == GameState.PAUSED || snapshot.state() == GameState.WIN || snapshot.state() == GameState.LOSE);
    }
    private void help() {
        held.clear();
        if (engine != null && engine.state() == GameState.PLAYING) command(GameCommand.Action.PAUSE);
        JTextArea text = new JTextArea("Tujuan: kalahkan 5 enemy dan Draco, lalu masuk X sebelum 300 detik.\n"
                + "Draco rentan 4 detik setelah Fire Breath atau Swoop. Hindari ! dan ^.\n\n"
                + "P1: WASD gerak; Spasi bomb; 1/2/3 jenis; Q remote; Shift perisai.\n"
                + "P2: Panah gerak; Enter bomb; J/K/L jenis; / remote; Ctrl perisai.\n"
                + "P atau Escape: jeda/lanjut. Saat jendela kehilangan fokus, game dijeda.\n\n"
                + "Normal: fuse 3 s. Pumped: 4,5 s, jangkauan +2, menghancurkan R.\n"
                + "Remote: ambil r, pilih jenis Remote, lalu detonasi milik sendiri.\n"
                + "Bomb Kick: bergerak ke arah bomb; bomb meluncur sampai terhalang.\n"
                + "Perisai: kebal 2 s, cooldown 12 s. Pause membekukan cooldown.\n\n"
                + "+ kapasitas | f jangkauan | s kecepatan | r remote | h nyawa\n"
                + "Co-op: power-up untuk pengambil; skor/timer bersama; ledakan dapat\n"
                + "melukai kedua pemain. LOSE jika keduanya habis nyawa atau waktu habis.\n\n"
                + "Map Maker: pilih tile lalu klik atau Tab/Spasi. Urungkan membatalkan\n"
                + "edit. Simpan/Muat memakai satu file .map. Pakai map untuk bermain.\n"
                + "Validasi memeriksa rute dan keterjangkauan; coba bermain untuk\n"
                + "memastikan map buatan dapat diselesaikan sebelum batas waktu.");
        text.setEditable(false); text.setCaretPosition(0); text.setRows(22); text.setColumns(68);
        JOptionPane.showMessageDialog(this, new JScrollPane(text), "Cara bermain", JOptionPane.INFORMATION_MESSAGE);
        if (game.isShowing()) arena.requestFocusInWindow();
    }
    private void bindKeys() {
        int[] keys = {KeyEvent.VK_W, KeyEvent.VK_A, KeyEvent.VK_S, KeyEvent.VK_D,
                KeyEvent.VK_UP, KeyEvent.VK_RIGHT, KeyEvent.VK_DOWN, KeyEvent.VK_LEFT};
        for (int key : keys) {
            bind(key, false, () -> { if (engine != null && engine.state() == GameState.PLAYING) held.add(key); });
            bind(key, true, () -> held.remove(key));
        }
        bind(KeyEvent.VK_P, false, () -> command(GameCommand.Action.PAUSE));
        bind(KeyEvent.VK_ESCAPE, false, () -> command(GameCommand.Action.PAUSE));
        bindPlayer(KeyEvent.VK_SPACE, 0, GameCommand.Action.PLACE);
        bindPlayer(KeyEvent.VK_Q, 0, GameCommand.Action.DETONATE);
        bindPlayer(KeyEvent.VK_SHIFT, 0, GameCommand.Action.SHIELD);
        bindPlayer(KeyEvent.VK_ENTER, 1, GameCommand.Action.PLACE);
        bindPlayer(KeyEvent.VK_SLASH, 1, GameCommand.Action.DETONATE);
        bindPlayer(KeyEvent.VK_CONTROL, 1, GameCommand.Action.SHIELD);
        int[] p1 = {KeyEvent.VK_1, KeyEvent.VK_2, KeyEvent.VK_3}, p2 = {KeyEvent.VK_J, KeyEvent.VK_K, KeyEvent.VK_L};
        for (int i = 0; i < BombType.values().length; i++) {
            bindPlayer(p1[i], 0, new GameCommand.Select(BombType.values()[i]));
            bindPlayer(p2[i], 1, new GameCommand.Select(BombType.values()[i]));
        }
    }
    private void bindPlayer(int key, int player, GameCommand command) {
        bind(key, false, () -> { if (engine != null && engine.state() == GameState.PLAYING) command(new GameCommand.ForPlayer(player, command)); });
    }
    private void bind(int key, boolean release, Runnable action) {
        String name = key + ":" + release;
        // Bind modifier combinations too, so holding a shield key does not interrupt movement.
        int[] modifiers = {0, KeyEvent.SHIFT_DOWN_MASK, KeyEvent.CTRL_DOWN_MASK, KeyEvent.SHIFT_DOWN_MASK | KeyEvent.CTRL_DOWN_MASK};
        for (int modifier : modifiers) game.getInputMap(JPanel.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key, modifier, release), name);
        game.getActionMap().put(name, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) {
                if (release) pressed.remove(key);
                else if (!held.contains(key) && !pressed.add(key)) return;
                action.run();
            }
        });
        if (!release) {
            String releaseName = key + ":true";
            for (int modifier : modifiers) game.getInputMap(JPanel.WHEN_IN_FOCUSED_WINDOW)
                    .put(KeyStroke.getKeyStroke(key, modifier, true), releaseName);
            game.getActionMap().put(releaseName, new AbstractAction() {
                @Override public void actionPerformed(ActionEvent event) { pressed.remove(key); held.remove(key); }
            });
        }
    }
    private static void button(JPanel parent, String label, Runnable action) {
        JButton button = new JButton(label); button.addActionListener(event -> action.run()); parent.add(button);
    }
}
