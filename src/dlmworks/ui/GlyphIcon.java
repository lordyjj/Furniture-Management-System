package dlmworks.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.Icon;

final class GlyphIcon implements Icon {
    private final Glyph glyph;
    private final Color color;

    GlyphIcon(Glyph glyph, Color color) {
        this.glyph = glyph;
        this.color = color;
    }

    // --- Getters ---
    public Glyph getGlyph() { return glyph; }
    public Color getColor() { return color; }

    @Override public int getIconWidth() { return 18; }
    @Override public int getIconHeight() { return 18; }

    // --- Draws the vector lines for each icon type ---
    @Override
    public void paintIcon(Component c, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.setColor(c != null && !c.isEnabled() ? new Color(165, 155, 147) : getColor());
            g.translate(x, y);
            g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (getGlyph()) {
                case BACK -> {
                    g.drawLine(4, 9, 15, 9);
                    g.drawPolyline(new int[]{9, 4, 9}, new int[]{4, 9, 14}, 3);
                }
                case ARROW -> {
                    g.drawLine(3, 9, 14, 9);
                    g.drawPolyline(new int[]{9, 14, 9}, new int[]{4, 9, 14}, 3);
                }
                case PLUS -> {
                    g.drawLine(9, 3, 9, 15);
                    g.drawLine(3, 9, 15, 9);
                }
                case CLOSE -> {
                    g.drawLine(4, 4, 14, 14);
                    g.drawLine(14, 4, 4, 14);
                }
                case CHECK -> g.drawPolyline(new int[]{3, 7, 15}, new int[]{9, 13, 5}, 3);
                case SORT -> {
                    g.drawLine(3, 4, 15, 4);
                    g.drawLine(3, 9, 11, 9);
                    g.drawLine(3, 14, 7, 14);
                }
                case TRASH -> {
                    g.drawLine(3, 5, 15, 5);
                    g.drawPolyline(new int[]{7, 7, 11, 11}, new int[]{5, 3, 3, 5}, 4);
                    g.drawPolyline(new int[]{5, 6, 12, 13}, new int[]{5, 15, 15, 5}, 4);
                    g.drawLine(8, 8, 8, 12);
                    g.drawLine(10, 8, 10, 12);
                }
                case CART -> {
                    g.drawPolyline(new int[]{1, 4, 6, 14, 15, 5}, new int[]{3, 3, 11, 11, 5, 5}, 6);
                    g.fillOval(6, 13, 3, 3);
                    g.fillOval(12, 13, 3, 3);
                }
                case EDIT -> {
                    g.drawPolygon(new int[]{5, 12, 15, 8}, new int[]{10, 3, 6, 13}, 4);
                    g.drawPolygon(new int[]{5, 8, 3}, new int[]{10, 13, 15}, 3);
                }
                case BOX -> {
                    g.drawRoundRect(3, 3, 12, 4, 1, 1);
                    g.drawRoundRect(4, 7, 10, 8, 1, 1);
                    g.drawLine(7, 10, 11, 10);
                }
                case LIST -> {
                    g.drawLine(6, 4, 15, 4);
                    g.drawLine(6, 9, 15, 9);
                    g.drawLine(6, 14, 15, 14);
                    g.fillOval(2, 3, 2, 2);
                    g.fillOval(2, 8, 2, 2);
                    g.fillOval(2, 13, 2, 2);
                }
                case USER -> {
                    g.drawOval(6, 2, 6, 6);
                    g.drawArc(3, 10, 12, 12, 0, 180);
                }
                case LOGOUT -> {
                    g.drawPolyline(new int[]{7, 3, 3, 7}, new int[]{3, 3, 15, 15}, 4);
                    g.drawLine(7, 9, 15, 9);
                    g.drawPolyline(new int[]{12, 15, 12}, new int[]{6, 9, 12}, 3);
                }
                case LOGIN -> {
                    g.drawPolyline(new int[]{11, 15, 15, 11}, new int[]{3, 3, 15, 15}, 4);
                    g.drawLine(3, 9, 11, 9);
                    g.drawPolyline(new int[]{8, 11, 8}, new int[]{6, 9, 12}, 3);
                }
                case KEY -> {
                    g.drawOval(2, 5, 7, 7);
                    g.drawLine(9, 8, 16, 8);
                    g.drawLine(13, 8, 13, 11);
                    g.drawLine(16, 8, 16, 11);
                }
                case PHOTO -> {
                    g.drawRoundRect(2, 3, 14, 12, 2, 2);
                    g.fillOval(5, 6, 3, 3);
                    g.drawPolyline(new int[]{3, 7, 10, 12, 15}, new int[]{13, 9, 12, 10, 13}, 5);
                }
                case STORE -> {
                    g.drawRect(3, 8, 12, 7);
                    g.drawPolyline(new int[]{2, 4, 14, 16}, new int[]{8, 3, 3, 8}, 4);
                    g.drawRect(7, 11, 4, 4);
                }
                case EYE -> {
                    g.drawOval(2, 4, 14, 10);
                    g.fillOval(7, 7, 4, 4);
                }
                case HOME -> {
                    g.drawPolyline(new int[]{2, 9, 16}, new int[]{9, 3, 9}, 3);
                    g.drawPolyline(new int[]{4, 4, 14, 14}, new int[]{9, 15, 15, 9}, 4);
                }
                case CHART -> {
                    g.drawLine(3, 15, 15, 15);
                    g.drawRect(4, 9, 3, 6);
                    g.drawRect(8, 5, 3, 10);
                    g.drawRect(12, 7, 3, 8);
                }
                case DOWNLOAD -> {
                    g.drawLine(9, 3, 9, 11);
                    g.drawPolyline(new int[]{5, 9, 13}, new int[]{8, 12, 8}, 3);
                    g.drawLine(3, 15, 15, 15);
                }
                default -> { }
            }
        } finally {
            g.dispose();
        }
    }
}