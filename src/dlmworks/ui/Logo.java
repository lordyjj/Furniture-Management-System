package dlmworks.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.*;

final class Logo {
    private static final BufferedImage IMAGE = LogoData.load();

    private Logo() {}

    // --- Draws the logo into a square of s x s pixels ---
    static void paint(Graphics2D g, int s) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (IMAGE != null) {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(IMAGE, 0, 0, s, s, null);
            return;
        }
        // --- Fallback drawn logo if image fails to load ---
        g.setColor(Theme.RED);
        int arc = (int) Math.round(s * 0.26);
        g.fillRoundRect(0, 0, s, s, arc, arc);
        g.setColor(Theme.BG);
        g.setFont(new Font(Font.SERIF, Font.BOLD, (int) Math.round(s * 0.6)));
        FontMetrics fm = g.getFontMetrics();
        g.drawString("F", (s - fm.stringWidth("F")) / 2, (s - fm.getHeight()) / 2 + fm.getAscent());
    }

    // --- Creates a window icon image ---
    static BufferedImage icon(int size) {
        BufferedImage icon = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = icon.createGraphics();
        try {
            paint(g, size);
        } finally {
            g.dispose();
        }
        return icon;
    }

    // --- Returns a Swing component that renders the logo ---
    static JComponent component(String shopName, int size) {
        JComponent c = new JComponent() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                try {
                    Logo.paint(g, Math.min(getWidth(), getHeight()));
                } finally {
                    g.dispose();
                }
            }

            @Override
            public javax.accessibility.AccessibleContext getAccessibleContext() {
                if (accessibleContext == null) {
                    accessibleContext = new AccessibleJComponent() { };
                }
                return accessibleContext;
            }
        };
        Dimension d = new Dimension(size, size);
        c.setPreferredSize(d);
        c.setMinimumSize(d);
        c.setMaximumSize(d);
        c.getAccessibleContext().setAccessibleName(shopName + " logo");
        return c;
    }

    // --- Small logo + shop name shown at the top of every page ---
    static JComponent brandMark(String shopName, int size) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.X_AXIS));
        JComponent mark = component(shopName, size);
        mark.setAlignmentY(Component.CENTER_ALIGNMENT);
        JLabel name = Ui.label(shopName, 15, Theme.RED, true);
        name.setFont(new Font(Font.SERIF, Font.BOLD, 15));
        name.setAlignmentY(Component.CENTER_ALIGNMENT);
        p.add(mark);
        p.add(Box.createHorizontalStrut(8));
        p.add(name);
        return p;
    }
}