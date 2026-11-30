package nangor.gui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RadialGradientPaint;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.AbstractAction;
import javax.swing.KeyStroke;

@SuppressWarnings("serial")
final class IntroScreen extends JPanel {
    private static final long BACKGROUND_FADE = 1_200_000_000L, BUTTON_DELAY = 900_000_000L, BUTTON_FADE = 600_000_000L;
    private final JButton start;
    private boolean started;
    private long startedAt;
    private float backgroundAlpha, buttonAlpha;

    IntroScreen(Runnable continueToMenu) {
        super(new GridBagLayout()); setBackground(Color.BLACK);
        getAccessibleContext().setAccessibleName("Pembuka Green Garden");
        start = new JButton("Mulai Permainan") {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                try {
                    int offset = getModel().isPressed() ? 2 : 0;
                    GameAssets.draw(g, "intro-button", 0, offset, getWidth(), getHeight() - 4);
                    g.setFont(getFont()); g.setColor(new Color(0x201509));
                    int width = g.getFontMetrics().stringWidth(getText());
                    int x = (getWidth() - width) / 2, y = (getHeight() + g.getFontMetrics().getAscent() - g.getFontMetrics().getDescent()) / 2 + offset;
                    g.drawString(getText(), x, y);
                    if (hasFocus() || getModel().isRollover()) {
                        g.fillRect(x, y + 5, width, 2);
                        g.fillPolygon(new int[]{x - 20, x - 12, x - 20}, new int[]{y - 14, y - 8, y - 2}, 3);
                    }
                } finally { g.dispose(); }
            }
        };
        start.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 23));
        start.setPreferredSize(new Dimension(440, 100));
        start.setOpaque(false); start.setContentAreaFilled(false); start.setBorder(BorderFactory.createEmptyBorder());
        start.setFocusPainted(false); start.setRolloverEnabled(true);
        start.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        start.setEnabled(false); start.setVisible(false);
        start.addActionListener(event -> {
            if (start.isEnabled()) { start.setEnabled(false); continueToMenu.run(); }
        });
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ENTER"), "continue");
        getActionMap().put("continue", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent event) { start.doClick(); }
        });
        add(start);
    }

    JButton button() { return start; }

    void advance(long now) {
        if (start.isEnabled()) return;
        if (!started) { startedAt = now; started = true; }
        long elapsed = Math.max(0, now - startedAt);
        backgroundAlpha = Math.min(1f, elapsed / (float) BACKGROUND_FADE);
        buttonAlpha = Math.max(0f, Math.min(1f, (elapsed - BUTTON_DELAY) / (float) BUTTON_FADE));
        start.setVisible(buttonAlpha > 0);
        if (buttonAlpha >= 1) { start.setEnabled(true); start.requestFocusInWindow(); }
        revalidate(); repaint();
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (getWidth() == 0 || getHeight() == 0) return;
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            var background = GameAssets.image("intro-background");
            double scale = Math.max(getWidth() / (double) background.getWidth(), getHeight() / (double) background.getHeight());
            int width = (int) Math.ceil(background.getWidth() * scale), height = (int) Math.ceil(background.getHeight() * scale);
            g.setComposite(AlphaComposite.SrcOver.derive(backgroundAlpha));
            g.drawImage(background, (getWidth() - width) / 2, (getHeight() - height) / 2, width, height, null);
            g.setComposite(AlphaComposite.SrcOver); g.setColor(new Color(0, 0, 0, 140));
            g.fillRect(0, 0, getWidth(), getHeight());
            // Keep the center darker so the wooden button remains the focal point.
            g.setPaint(new RadialGradientPaint(getWidth() / 2f, getHeight() / 2f,
                    Math.max(getWidth(), getHeight()) * 0.6f, new float[]{0, 1},
                    new Color[]{new Color(0, 0, 0, 120), new Color(0, 0, 0, 0)}));
            g.fillRect(0, 0, getWidth(), getHeight());
        } finally { g.dispose(); }
    }

    @Override protected void paintChildren(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        try { g.setComposite(AlphaComposite.SrcOver.derive(buttonAlpha)); super.paintChildren(g); }
        finally { g.dispose(); }
    }
}
