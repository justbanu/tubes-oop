package nangor.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import nangor.core.MapDefinition;
import nangor.core.MapValidationException;

@SuppressWarnings("serial")
public final class MapEditor extends JDialog {
    private MapDraft draft;
    private final JButton[][] tiles = new JButton[MapDefinition.HEIGHT][MapDefinition.WIDTH];
    private final JLabel status = new JLabel("Pilih jenis tile, lalu klik arena. Tab dan Spasi juga bisa dipakai.");
    private final JComboBox<String> palette = new JComboBox<>();
    private final JButton undo = new JButton("Urungkan");
    private List<String> saved;

    public MapEditor(Window owner, MapDefinition map, Consumer<MapDefinition> apply) {
        super(owner, "Map Maker", ModalityType.APPLICATION_MODAL);
        draft = new MapDraft(map); saved = draft.rows();
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent event) { close(); }
        });
        JPanel root = new JPanel(new BorderLayout(8, 8)); root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        root.setBackground(GameTheme.PAPER);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controls.setOpaque(false); GameTheme.button(undo);
        for (char tile : ".#DRPEBX+fsrh".toCharArray()) palette.addItem(tile + "  " + SwingRenderer.tileName(tile));
        palette.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value,
                    int index, boolean selected, boolean focus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focus);
                if (value instanceof String text) label.setIcon(GameAssets.tileIcon(text.charAt(0), 24));
                return label;
            }
        });
        JLabel tileLabel = new JLabel("Jenis tile:"); tileLabel.setLabelFor(palette);
        controls.add(tileLabel); controls.add(palette); controls.add(undo);
        undo.addActionListener(event -> { draft.undo(); refresh(); });
        root.add(controls, BorderLayout.NORTH);
        JPanel grid = new JPanel(new GridLayout(MapDefinition.HEIGHT, MapDefinition.WIDTH, 1, 1));
        for (int y = 0; y < MapDefinition.HEIGHT; y++) for (int x = 0; x < MapDefinition.WIDTH; x++) {
            int column = x, row = y;
            JButton button = new JButton(); GameTheme.button(button);
            button.setBorder(BorderFactory.createLineBorder(GameTheme.FOREST, 1));
            button.setPreferredSize(new java.awt.Dimension(44, 40));
            button.addActionListener(event -> {
                draft.paint(column, row, ((String) palette.getSelectedItem()).charAt(0)); refresh();
            });
            button.setEnabled(x > 0 && y > 0 && x < MapDefinition.WIDTH - 1 && y < MapDefinition.HEIGHT - 1);
            tiles[y][x] = button; grid.add(button);
        }
        root.add(new JScrollPane(grid), BorderLayout.CENTER);
        JPanel footer = new JPanel(new BorderLayout(4, 4)); footer.add(status, BorderLayout.NORTH);
        footer.setOpaque(false);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.setOpaque(false);
        addButton(actions, "Validasi", () -> {
            try { draft.validate(); status.setText("Map valid: spawn, rute, power-up, dan exit dapat dicapai."); }
            catch (MapValidationException e) { error(e); }
        });
        addButton(actions, "Simpan map", this::save);
        addButton(actions, "Muat map", this::load);
        addButton(actions, "Pakai map", () -> {
            try { apply.accept(draft.validate()); dispose(); }
            catch (MapValidationException e) { error(e); }
        });
        addButton(actions, "Tutup", this::close);
        footer.add(actions, BorderLayout.CENTER);
        footer.add(new JLabel("Wajib: 1 P, 5 E, 1 B, 1 X, minimal 1 D/R/r. Rute enemy dibuat otomatis."), BorderLayout.SOUTH);
        root.add(footer, BorderLayout.SOUTH); setContentPane(root);
        getRootPane().registerKeyboardAction(event -> close(), KeyStroke.getKeyStroke("ESCAPE"), JPanel.WHEN_IN_FOCUSED_WINDOW);
        refresh(); pack(); setSize(Math.max(760, getWidth()), Math.max(580, getHeight()));
        setLocationRelativeTo(owner);
    }

    private void refresh() {
        for (int y = 0; y < tiles.length; y++) for (int x = 0; x < tiles[y].length; x++) {
            char tile = draft.rows().get(y).charAt(x); JButton button = tiles[y][x];
            button.setText(""); button.setIcon(GameAssets.tileIcon(tile, 34));
            button.setDisabledIcon(button.getIcon()); button.setBackground(GameTheme.PAPER);
            String name = "Kolom " + (x + 1) + ", baris " + (y + 1) + ": " + SwingRenderer.tileName(tile);
            button.setToolTipText(name); button.getAccessibleContext().setAccessibleName(name);
        }
        undo.setEnabled(draft.canUndo());
        status.setText(draft.rows().equals(saved) ? "Map belum diubah." : "Ada perubahan map yang belum disimpan.");
    }
    private void save() {
        try {
            draft.validate();
            JFileChooser chooser = new JFileChooser(); chooser.setSelectedFile(new java.io.File("custom-garden.map"));
            if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
            if (chooser.getSelectedFile().exists() && JOptionPane.showConfirmDialog(this, "Ganti file map yang sudah ada?",
                    "Konfirmasi simpan", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            draft.save(chooser.getSelectedFile().toPath()); saved = draft.rows();
            status.setText("Map disimpan: " + chooser.getSelectedFile().getName());
        } catch (IOException | MapValidationException e) { error(e); }
    }
    private void load() {
        if (!discard()) return;
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try { draft = MapDraft.load(chooser.getSelectedFile().toPath()); saved = draft.rows(); refresh(); }
        catch (IOException | MapValidationException e) { error(e); }
    }
    private boolean discard() {
        return draft.rows().equals(saved) || JOptionPane.showConfirmDialog(this, "Lanjut tanpa menyimpan perubahan map?",
                "Perubahan map", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }
    private void close() { if (discard()) dispose(); }
    private void error(Exception e) { status.setText("Map belum valid. Periksa pesan kesalahan."); JOptionPane.showMessageDialog(this, e.getMessage(), "Map Maker", JOptionPane.ERROR_MESSAGE); }
    private static void addButton(JPanel parent, String label, Runnable action) {
        JButton button = new JButton(label); GameTheme.button(button); button.addActionListener(event -> action.run()); parent.add(button);
    }
}
