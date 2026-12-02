package nangor.gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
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
import javax.swing.SwingUtilities;
import nangor.core.GameCommand;
import nangor.core.GameSnapshot;
import nangor.core.GameState;
import nangor.core.MapDefinition;

@SuppressWarnings("serial")
public final class GameWindow extends JFrame {
    private final GameController controller;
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

    public GameWindow(MapDefinition map, long seed) {
        super("Nangor Blast: Green Garden");
        if (!SwingUtilities.isEventDispatchThread()) throw new IllegalStateException("GUI harus dibuat pada EDT");
        controller = new GameController(this, map, seed);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        transition = new MenuTransition(() -> cards.show(screens, "menu")); setGlassPane(transition);
        intro = new IntroScreen(controller::openMenu, this::dispose);
        screens.add(intro, "intro"); screens.add(menu(), "menu"); screens.add(game(), "game"); setContentPane(screens);
        controller.bindKeys(game); controller.startLoop();
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent event) { controller.close(); }
        });
        addWindowFocusListener(new WindowAdapter() {
            @Override public void windowLostFocus(WindowEvent event) {
                controller.focusLost();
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
                GameTheme.woodenButton("Mulai permainan", controller::startGame),
                GameTheme.woodenButton("Map Maker", controller::editMap),
                GameTheme.woodenButton("Cara bermain", controller::help),
                GameTheme.woodenButton("Kembali", controller::returnToIntro));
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
        JButton reset = GameTheme.woodenButton("Reset", controller::resetMap);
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
        pause.addActionListener(event -> { controller.command(GameCommand.Action.PAUSE); arena.requestFocusInWindow(); }); actions.add(pause);
        restart.addActionListener(event -> { controller.restart(); arena.requestFocusInWindow(); }); actions.add(restart);
        button(actions, "Menu", controller::backToMenu); button(actions, "Cara bermain", controller::help);
        footer.add(actions);
        for (java.awt.Component component : footer.getComponents())
            if (component instanceof javax.swing.JComponent child) {
                child.setForeground(GameTheme.INK); child.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
            }
        game.add(footer, BorderLayout.SOUTH); return game;
    }

    boolean cooperative() { return coop.isSelected(); }
    boolean bombKick() { return kick.isSelected(); }
    void fadeToMenu(long now) { transition.begin(now); }
    void showMenu() { cards.show(screens, "menu"); }
    void showIntro() { intro.reset(); cards.show(screens, "intro"); }
    void setMapName(String name) { mapLabel.setText(name); }

    void editMap(MapDefinition map, java.util.function.Consumer<MapDefinition> apply) {
        new MapEditor(this, map, apply).setVisible(true);
    }

    void showError(String title, String message) { JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE); }

    void showGame(GameSnapshot snapshot) {
        cards.show(screens, "game"); render(snapshot); arena.requestFocusInWindow();
    }

    boolean advanceAnimations(long now) {
        if (transition.running()) { transition.advance(now); return true; }
        if (intro.isShowing()) { intro.advance(now); return true; }
        return false;
    }

    void render(GameSnapshot snapshot) {
        arena.render(snapshot);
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
    void showHelp() {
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
    private static JButton button(JPanel parent, String label, Runnable action) {
        JButton button = new JButton(label); GameTheme.button(button);
        button.addActionListener(event -> action.run()); parent.add(button); return button;
    }
}
