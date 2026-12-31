package dlmworks.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.ButtonModel;
import javax.swing.JButton;
import javax.swing.border.EmptyBorder;

final class RoundButton extends JButton {
    private boolean primary;
    private boolean danger;
    private int radius = Theme.CORNER_RADIUS;

    RoundButton(boolean primary, boolean danger) {
        this.primary = primary;
        this.danger = danger;
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setBorder(new EmptyBorder(9, 16, 9, 16));
        setIconTextGap(8);
        setFont(Theme.sans(Font.BOLD, 12));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    // --- Getters and Setters ---
    public boolean isPrimary() { return primary; }
    public void setPrimary(boolean primary) { this.primary = primary; repaint(); }

    public boolean isDanger() { return danger; }
    public void setDanger(boolean danger) { this.danger = danger; repaint(); }

    public int getRadius() { return radius; }
    public void setRadius(int radius) { this.radius = radius; repaint(); }

    // --- Draws the rounded button shape and border ---
    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            ButtonModel m = getModel();
            Color fill = getBackground();

            if (!isEnabled()) {
                fill = new Color(235, 230, 224);
            } else if (m.isPressed()) {
                fill = mix(fill, Color.BLACK, 0.16);
            } else if (m.isRollover()) {
                fill = primary ? mix(fill, Color.WHITE, 0.12) : new Color(246, 239, 231);
            }

            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), radius * 2, radius * 2);

            if (!primary) {
                g.setColor(danger ? new Color(220, 170, 162) : Theme.EDGE);
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius * 2, radius * 2);
            }
        } finally {
            g.dispose();
        }
        super.paintComponent(graphics);
    }

    // --- Helper to blend two colors for hover/pressed states ---
    private static Color mix(Color a, Color b, double t) {
        return new Color(
                (int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }
}