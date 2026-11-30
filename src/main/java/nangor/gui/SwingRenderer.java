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
import nangor.core.GameState;
import nangor.core.Position;
import nangor.core.Direction;
import nangor.terminal.Renderer;

@SuppressWarnings("serial")
public final class SwingRenderer extends JPanel implements Renderer {
    private GameSnapshot snapshot;
    public SwingRenderer() {
        setPreferredSize(new Dimension(756, 540)); setMinimumSize(new Dimension(420, 300));
        setBackground(GameTheme.FOREST);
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
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(10, cell / 5)));
            for (int y = 0; y < MapDefinition.HEIGHT; y++) for (int x = 0; x < MapDefinition.WIDTH; x++) {
                char tile = snapshot.board().get(y).charAt(x);
                int px = left + x * cell, py = top + y * cell;
                GameAssets.draw(g, "floor", px, py, cell, cell);
                if ("#DRX+fsrh".indexOf(tile) >= 0)
                    GameAssets.draw(g, GameAssets.tile(tile), px, py, cell, cell);
            }
            for (Position p : snapshot.warning()) drawAt(g, "warning", p, left, top, cell);
            for (Position p : snapshot.attack()) drawAt(g, "attack", p, left, top, cell);
            for (Position p : snapshot.explosions()) drawAt(g, explosionArt(snapshot, p), p, left, top, cell);
            for (var bomb : snapshot.bombs()) if (bomb.armed())
                drawAt(g, GameAssets.tile(bomb.type().symbol), bomb.position(), left, top, cell);
            for (var enemy : snapshot.enemies())
                drawAt(g, enemy.kind().equals("DRACO") ? "draco" : "enemy", enemy.position(), left, top, cell);
            for (int i = 0; i < snapshot.players().size(); i++) {
                var player = snapshot.players().get(i);
                if (player.lives() <= 0) continue;
                drawAt(g, "player" + (i + 1), player.position(), left, top, cell);
                if (player.invulnerable()) drawAt(g, "shield", player.position(), left, top, cell);
                int x = left + player.position().x() * cell, y = top + player.position().y() * cell;
                String number = String.valueOf(i + 1); int width = g.getFontMetrics().stringWidth(number) + 6;
                g.setColor(GameTheme.PAPER); g.fillRect(x + 1, y + 1, width, g.getFontMetrics().getHeight());
                g.setColor(GameTheme.INK); g.drawString(number, x + 4, y + g.getFontMetrics().getAscent() + 1);
            }
            if (snapshot.state() == GameState.PAUSED || snapshot.state() == GameState.WIN || snapshot.state() == GameState.LOSE) {
                String label = switch (snapshot.state()) {
                    case WIN -> "Kebun terselamatkan!"; case LOSE -> "Perjalanan berakhir"; default -> "Permainan dijeda";
                };
                g.setFont(getFont().deriveFont(Font.BOLD, 22f));
                int width = g.getFontMetrics().stringWidth(label) + 40, x = (getWidth() - width) / 2, y = top + cell + 10;
                g.setColor(GameTheme.PAPER); g.fillRect(x, y, width, 44);
                g.setColor(GameTheme.FOREST); g.drawRect(x, y, width, 44); g.drawString(label, x + 20, y + 29);
            }
            if (hasFocus()) {
                g.setColor(GameTheme.PAPER); g.setStroke(new java.awt.BasicStroke(2));
                g.drawRect(1, 1, getWidth() - 3, getHeight() - 3);
            }
        } finally { g.dispose(); }
    }

    private static void drawAt(Graphics2D g, String art, Position p, int left, int top, int cell) {
        GameAssets.draw(g, art, left + p.x() * cell, top + p.y() * cell, cell, cell);
    }

    static String explosionArt(GameSnapshot snapshot, Position p) {
        boolean horizontal = snapshot.explosions().contains(p.step(Direction.LEFT)) || snapshot.explosions().contains(p.step(Direction.RIGHT));
        boolean vertical = snapshot.explosions().contains(p.step(Direction.UP)) || snapshot.explosions().contains(p.step(Direction.DOWN));
        if ((horizontal && vertical) || snapshot.bombs().stream().anyMatch(b -> !b.armed() && b.position().equals(p)))
            return "explosion-center";
        return horizontal ? "explosion-horizontal" : vertical ? "explosion-vertical" : "explosion-center";
    }
}
