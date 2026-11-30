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
    private final MenuTransition transition;
    private final IntroScreen intro;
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
        transition = new MenuTransition(() -> cards.show(screens, "menu")); setGlassPane(transition);
        intro = new IntroScreen(() -> transition.begin(System.nanoTime()), this::dispose);
        screens.add(intro, "intro"); screens.add(menu(), "menu"); screens.add(game(), "game"); setContentPane(screens);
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
        setMinimumSize(new Dimension(820, 760)); setSize(1100, 820); setLocationByPlatform(true);
    }

    public void setModes(boolean cooperative, boolean bombKick) {
        coop.setSelected(cooperative); kick.setSelected(bombKick);
    }

    private JPanel menu() {
        JPanel outer = new JPanel(new java.awt.GridBagLayout()) {
            @Override protected void paintComponent(java.awt.Graphics graphics) {
                super.paintComponent(graphics);
                var background = GameAssets.image("menu-background");
                double scale = Math.max(getWidth() / (double) background.getWidth(), getHeight() / (double) background.getHeight());
                int width = (int) Math.ceil(background.getWidth() * scale), height = (int) Math.ceil(background.getHeight() * scale);
                graphics.drawImage(background, getWidth() - width, (getHeight() - height) / 2, width, height, null);
            }
        };
        JPanel content = new JPanel(new java.awt.GridBagLayout()); content.setOpaque(false);
        java.awt.GridBagConstraints row = new java.awt.GridBagConstraints(); row.gridx = 0; row.gridy = 0;
        row.insets = new java.awt.Insets(0, 0, 8, 0);
        JLabel title = new JLabel(GameAssets.icon("logo", 360, 144)); title.getAccessibleContext().setAccessibleName("Nangor Blast");
        content.add(title, row);
        java.util.List<JButton> actions = java.util.List.of(
                GameTheme.woodenButton("Mulai permainan", this::start),
                GameTheme.woodenButton("Map Maker", () -> new MapEditor(this, this.map, chosen -> {
                    this.map = chosen; mapLabel.setText("Map: kreasi pemain");
                }).setVisible(true)),
                GameTheme.woodenButton("Cara bermain", this::help),
                GameTheme.woodenButton("Kembali", () -> {
                    held.clear(); pressed.clear(); intro.reset(); cards.show(screens, "intro");
                }));
        for (JButton action : actions) {
            row.gridy++; row.insets = new java.awt.Insets(0, 0, 2, 0);
            action.setPreferredSize(new Dimension(360, 80)); action.setFont(GameAssets.font(24f)); content.add(action, row);
        }
        JPanel settings = new JPanel() {
            @Override protected void paintComponent(java.awt.Graphics graphics) {
                super.paintComponent(graphics);
                GameAssets.draw((java.awt.Graphics2D) graphics, "menu-settings-panel", 0, 0, getWidth(), getHeight());
            }
        };
        settings.setOpaque(false); settings.setLayout(new BoxLayout(settings, BoxLayout.Y_AXIS));
        settings.setPreferredSize(new Dimension(360, 220)); settings.setBorder(BorderFactory.createEmptyBorder(28, 28, 24, 28));
        JLabel heading = new JLabel("Pengaturan"); heading.setFont(GameAssets.font(24f)); settings.add(heading);
        settings.add(Box.createVerticalStrut(6));
        JPanel mapRow = new JPanel(new BorderLayout(4, 0)); mapRow.setOpaque(false);
        mapLabel.setFont(GameAssets.font(18f)); mapLabel.setForeground(GameTheme.PAPER); mapRow.add(mapLabel, BorderLayout.CENTER);
        JButton reset = GameTheme.woodenButton("Reset", () -> { this.map = original; mapLabel.setText("Map: Green Garden asli"); });
        reset.setToolTipText("Kembali ke map Green Garden bawaan"); reset.setFont(GameAssets.font(16f));
        reset.setPreferredSize(new Dimension(76, 32)); mapRow.add(reset, BorderLayout.EAST);
        mapRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36)); settings.add(mapRow); settings.add(Box.createVerticalStrut(6));
        for (JCheckBox option : new JCheckBox[]{coop, kick}) {
            option.setFont(GameAssets.font(20f)); option.setForeground(GameTheme.PAPER); option.setOpaque(false);
            option.setIcon(GameAssets.icon("checkbox-off", 28, 28)); option.setSelectedIcon(GameAssets.icon("checkbox-on", 28, 28));
            option.setRolloverIcon(option.getIcon()); option.setRolloverSelectedIcon(option.getSelectedIcon());
            option.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            settings.add(option);
        }
        for (java.awt.Component component : settings.getComponents()) {
            component.setForeground(GameTheme.PAPER);
            if (component instanceof javax.swing.JComponent child) child.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        }
        row.gridy++; row.insets = new java.awt.Insets(6, 0, 0, 0); content.add(settings, row);
        java.awt.GridBagConstraints constraints = new java.awt.GridBagConstraints();
        constraints.weightx = 1; constraints.weighty = 1; constraints.anchor = java.awt.GridBagConstraints.WEST;
        constraints.insets = new java.awt.Insets(8, 40, 8, 24); outer.add(content, constraints); return outer;
    }

    private JPanel game() {
        game.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        game.setBackground(GameTheme.FOREST);
        JPanel hud = new JPanel(); hud.setLayout(new BoxLayout(hud, BoxLayout.Y_AXIS));
        hud.setBackground(GameTheme.PAPER); hud.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        score.setFont(score.getFont().deriveFont(Font.BOLD, 20f)); hud.add(score); hud.add(boss);
        boss.setIcon(GameAssets.icon("draco", 28, 28));
        for (int i = 0; i < playerLabels.length; i++) {
            JLabel label = playerLabels[i]; label.setIcon(GameAssets.icon("player" + (i + 1), 28, 28));
            label.setFont(label.getFont().deriveFont(12f)); hud.add(label);
        }
        for (java.awt.Component component : hud.getComponents()) component.setForeground(GameTheme.INK);
        game.add(hud, BorderLayout.NORTH); game.add(arena, BorderLayout.CENTER);
        JPanel footer = new JPanel(); footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setBackground(GameTheme.PAPER); footer.setBorder(BorderFactory.createEmptyBorder(8, 12, 4, 12));
        footer.add(message);
        footer.add(new JLabel("P1: WASD / Spasi bomb / 1,2,3 jenis / Q remote / Shift perisai"));
        footer.add(new JLabel("P2: Panah / Enter bomb / J,K,L jenis / / remote / Ctrl perisai"));
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0)); legend.setOpaque(false);
        String[] art = {"wall", "destructible", "reinforced", "enemy", "draco", "exit", "warning"};
        String[] names = {"Batu", "Peti", "Reinforced", "Enemy", "Draco", "Exit", "Bahaya"};
        for (int i = 0; i < art.length; i++) {
            JLabel label = new JLabel(names[i], GameAssets.icon(art[i], 20, 20), JLabel.LEFT);
            label.setForeground(GameTheme.INK); legend.add(label);
        }
        footer.add(legend);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.setOpaque(false); GameTheme.button(pause); GameTheme.button(restart);
        pause.addActionListener(event -> { command(GameCommand.Action.PAUSE); arena.requestFocusInWindow(); }); actions.add(pause);
        restart.addActionListener(event -> { held.clear(); command(GameCommand.Action.RESTART); arena.requestFocusInWindow(); }); actions.add(restart);
        button(actions, "Menu", this::back); button(actions, "Cara bermain", this::help);
        footer.add(actions);
        for (java.awt.Component component : footer.getComponents())
            if (component instanceof javax.swing.JComponent child) {
                child.setForeground(GameTheme.INK); child.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
            }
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
        if (transition.running()) { transition.advance(System.nanoTime()); return; }
        if (intro.isShowing()) { intro.advance(System.nanoTime()); return; }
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
        JPanel help = new JPanel(new BorderLayout()); help.add(new JScrollPane(text), BorderLayout.CENTER);
        JPanel items = new JPanel(new FlowLayout(FlowLayout.LEFT));
        String[] art = {"powerup-bomb", "powerup-fire", "powerup-speed", "powerup-remote", "powerup-heart", "shield"};
        String[] names = {"Kapasitas", "Jangkauan", "Speed", "Remote", "Nyawa", "Perisai"};
        for (int i = 0; i < art.length; i++) items.add(new JLabel(names[i], GameAssets.icon(art[i], 24, 24), JLabel.LEFT));
        help.add(items, BorderLayout.SOUTH);
        JOptionPane.showMessageDialog(this, help, "Cara bermain", JOptionPane.INFORMATION_MESSAGE);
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
    private static JButton button(JPanel parent, String label, Runnable action) {
        JButton button = new JButton(label); GameTheme.button(button);
        button.addActionListener(event -> action.run()); parent.add(button); return button;
    }
}
