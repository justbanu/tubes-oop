package nangor.gui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.plaf.basic.BasicButtonUI;

final class GameTheme {
    static final Color PAPER = new Color(0xFFF4D7), INK = new Color(0x253629), FOREST = new Color(0x27513B);
    private GameTheme() { }

    static void button(JButton button) {
        button.setForeground(INK); button.setBackground(PAPER); button.setRolloverEnabled(true);
        button.setFont(button.getFont().deriveFont(java.awt.Font.BOLD, 14f));
        button.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(FOREST, 2),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        button.setUI(new BasicButtonUI() {
            @Override public void update(Graphics graphics, JComponent component) {
                AbstractButton control = (AbstractButton) component;
                Color base = control.getBackground();
                graphics.setColor(!control.isEnabled() ? new Color(0xE0DACA) : control.getModel().isPressed()
                        ? base.darker() : control.getModel().isRollover() ? base.darker() : base);
                graphics.fillRect(0, 0, control.getWidth(), control.getHeight()); super.paint(graphics, component);
            }
            @Override protected void paintFocus(Graphics graphics, AbstractButton button, Rectangle view, Rectangle text, Rectangle icon) {
                Graphics2D g = (Graphics2D) graphics.create();
                try {
                    g.setColor(button.getBackground().equals(FOREST) ? PAPER : INK); g.setStroke(new java.awt.BasicStroke(2));
                    g.drawRect(4, 4, button.getWidth() - 9, button.getHeight() - 9);
                } finally { g.dispose(); }
            }
        });
    }
}
