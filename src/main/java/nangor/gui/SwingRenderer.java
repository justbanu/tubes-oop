package nangor.gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Objects;
import javax.swing.JPanel;
import nangor.core.GameSnapshot;
import nangor.core.MapDefinition;
import nangor.terminal.Renderer;

@SuppressWarnings("serial")
public final class SwingRenderer extends JPanel implements Renderer {
    private GameSnapshot snapshot;
    public SwingRenderer() {
        setPreferredSize(new Dimension(756, 540)); setMinimumSize(new Dimension(420, 300));
        setBackground(new Color(0xF5F3E8));
        setFocusable(true);
        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mousePressed(java.awt.event.MouseEvent event) { requestFocusInWindow(); }
        });
        addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent event) { repaint(); }
            @Override public void focusLost(java.awt.event.FocusEvent event) { repaint(); }
        });
        getAccessibleContext().setAccessibleName("Arena Green Garden");
    }
    @Override public void render(GameSnapshot next) {
        if (!Objects.equals(snapshot, next)) {
            snapshot = next;
            getAccessibleContext().setAccessibleDescription(String.join("\n", next.board())); repaint();
        }
    }
    public static Color tileColor(char tile) {
        return switch (tile) {
            case '#' -> new Color(0x304839);
            case 'D', 'R' -> new Color(0xDAC9A2);
            case '*', '^', '!' -> new Color(0xF4BD63);
            case 'P', 'p', '2' -> new Color(0xD7E9C8);
            default -> new Color(0xF5F3E8);
        };
    }
    public static String tileName(char tile) {
        return switch (tile) {
            case '#' -> "Dinding"; case '.' -> "Jalan"; case 'D' -> "Block rapuh"; case 'R' -> "Block reinforced";
            case 'P', 'p' -> "Pemain 1"; case '2' -> "Pemain 2"; case 'E' -> "Enemy"; case 'B' -> "Draco";
            case 'X' -> "Exit"; case '+' -> "Bomb Up"; case 'f' -> "Fire Up"; case 's' -> "Speed Up";
            case 'r' -> "Remote"; case 'h' -> "Heart"; case 'o' -> "Normal Bomb"; case 'O' -> "Pumped Bomb";
            case '@' -> "Remote Bomb"; case '*' -> "Ledakan"; case '!' -> "Peringatan"; case '^' -> "Serangan";
            default -> "Tile";
        };
    }
    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (snapshot == null || snapshot.board().isEmpty()) return;
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int cell = Math.min(getWidth() / MapDefinition.WIDTH, getHeight() / MapDefinition.HEIGHT);
            int left = (getWidth() - cell * MapDefinition.WIDTH) / 2, top = (getHeight() - cell * MapDefinition.HEIGHT) / 2;
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(14, cell / 2)));
            for (int y = 0; y < MapDefinition.HEIGHT; y++) for (int x = 0; x < MapDefinition.WIDTH; x++) {
                char tile = snapshot.board().get(y).charAt(x);
                int px = left + x * cell, py = top + y * cell;
                g.setColor(tileColor(tile)); g.fillRect(px, py, cell, cell);
                g.setColor(new Color(0x304839)); g.drawRect(px, py, cell, cell);
                if (tile != '#' && tile != '.') {
                    String label = tile == 'P' || tile == 'p' ? "1" : String.valueOf(tile);
                    int width = g.getFontMetrics().stringWidth(label);
                    g.setColor(Color.BLACK);
                    g.drawString(label, px + (cell - width) / 2, py + (cell + g.getFontMetrics().getAscent()) / 2 - 3);
                    if (tile == 'p' || (tile == '2' && snapshot.players().size() == 2 && snapshot.players().get(1).invulnerable()))
                        g.drawOval(px + 4, py + 4, cell - 8, cell - 8);
                }
            }
            if (hasFocus()) {
                g.setColor(Color.BLACK); g.setStroke(new java.awt.BasicStroke(2));
                g.drawRect(1, 1, getWidth() - 3, getHeight() - 3);
            }
        } finally { g.dispose(); }
    }
}
