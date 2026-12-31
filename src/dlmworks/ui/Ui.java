package dlmworks.ui;

import dlmworks.furnitask.Product;
import dlmworks.furnitask.ShopInfo;
import dlmworks.furnitask.Status;
import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;

/** Small factory methods for the components every screen uses. */
final class Ui {
    private Ui() {}

    /* ---------- layout containers ---------- */

    static JPanel stack() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }

    static JPanel card() {
        JPanel p = stack();
        p.setOpaque(true);
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.EDGE), new EmptyBorder(8, 8, 8, 8)));
        return p;
    }

    /** Thin horizontal line used under page headings. */
    static JComponent divider() {
        JPanel line = new JPanel();
        line.setBackground(Theme.EDGE);
        line.setPreferredSize(new Dimension(100, 1));
        line.setMinimumSize(new Dimension(0, 1));
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return line;
    }

    /** Adds a child left-aligned, followed by a small gap. */
    static void add(JPanel parent, JComponent child) {
        child.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(child);
        parent.add(Box.createVerticalStrut(5));
    }

    /** Adds a child centered horizontally, followed by a gap. */
    static void centered(JPanel parent, JComponent child, int gap) {
        child.setAlignmentX(Component.CENTER_ALIGNMENT);
        parent.add(child);
        if (gap > 0) parent.add(Box.createVerticalStrut(gap));
    }

    /** Keeps a small component (like a pill) at its own width instead of stretching. */
    static JComponent left(JComponent child) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.setOpaque(false);
        row.add(child);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, child.getPreferredSize().height + 2));
        return row;
    }

    /** Label on the left, value on the right, e.g. "Delivery fee ........ ₱150.00". */
    static JComponent twoColumn(String left, String right, Color color, boolean bold) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.add(label(left, 13, color, bold), BorderLayout.WEST);
        row.add(label(right, 13, color, bold), BorderLayout.EAST);
        return row;
    }

    /* ---------- text ---------- */

    static JLabel label(String value, int size, Color color, boolean bold) {
        JLabel label = new JLabel();
        label.putClientProperty("html.disable", true);
        label.setText(value);
        label.setFont(Theme.sans(bold ? Font.BOLD : Font.PLAIN, size));
        label.setForeground(color);
        return label;
    }

    static JTextArea wrap(String value) {
        JTextArea a = new JTextArea(value);
        a.setFont(Theme.sans(Font.PLAIN, 13));
        a.setForeground(Theme.INK);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setRows(1);
        a.setEditable(false);
        a.setFocusable(false);
        a.setOpaque(false);
        return a;
    }

    /* ---------- buttons ---------- */

    static JButton button(String title, boolean primary, Runnable click) {
        return button(title, primary, Glyph.forTitle(title), click);
    }

    static JButton button(String title, boolean primary, Glyph glyph, Runnable click) {
        boolean danger = !primary && (title.startsWith("Delete") || title.startsWith("Remove"));
        Color fg = primary ? Color.WHITE : danger ? Theme.RED : Theme.INK;
        RoundButton b = new RoundButton(primary, danger);
        b.putClientProperty("html.disable", true);
        b.setText(title.startsWith("+ ") ? title.substring(2) : title);
        b.setBackground(primary ? Theme.RED : Color.WHITE);
        b.setForeground(fg);
        if (glyph != Glyph.NONE) b.setIcon(new GlyphIcon(glyph, fg));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        if (click != null) b.addActionListener(e -> click.run());
        return b;
    }

    /* ---------- form fields ---------- */

    static JTextField field(JPanel panel, String title, String value) {
        JTextField input = new JTextField(value == null ? "" : value);
        formField(panel, title, input);
        return input;
    }

    static void formField(JPanel panel, String title, JComponent input) {
        JLabel label = label(title, 12, Theme.INK, true);
        label.setLabelFor(input);
        add(panel, label);
        input.setPreferredSize(new Dimension(150, 32));
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        add(panel, input);
    }

    /** A multi-line text box with a scroll bar, shown under a label. */
    static JTextArea textArea(JPanel panel, String title, String value, int rows) {
        JTextArea area = new JTextArea(value == null ? "" : value, rows, 20);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Theme.sans(Font.PLAIN, 13));
        area.setBorder(new EmptyBorder(3, 4, 3, 4));
        JLabel label = label(title, 12, Theme.INK, true);
        label.setLabelFor(area);
        add(panel, label);
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.EDGE));
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, rows * 20 + 10));
        add(panel, scroll);
        return area;
    }

    /** Runs the action every time the text in the field changes. */
    static void watch(JTextComponent field, Runnable action) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { action.run(); }
            public void removeUpdate(DocumentEvent e) { action.run(); }
            public void changedUpdate(DocumentEvent e) { action.run(); }
        });
    }

    /* ---------- badges and cards ---------- */

    static JComponent pill(String text, Color fg, Color bg) {
        JLabel l = new JLabel(text, SwingConstants.CENTER) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                try {
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setColor(bg);
                    g.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                } finally {
                    g.dispose();
                }
                super.paintComponent(graphics);
            }
        };
        l.putClientProperty("html.disable", true);
        l.setOpaque(false);
        l.setFont(Theme.sans(Font.BOLD, 11));
        l.setForeground(fg);
        l.setBorder(new EmptyBorder(3, 12, 3, 12));
        return l;
    }

    static JComponent statusPill(Status status) {
        return switch (status) {
            case PENDING -> pill("PENDING", Theme.AMBER, Theme.SOFT_AMBER);
            case PREPARING -> pill("PREPARING", Theme.BLUE, Theme.SOFT_BLUE);
            case OUT_FOR_DELIVERY -> pill("OUT FOR DELIVERY", Theme.PURPLE, Theme.SOFT_PURPLE);
            case COMPLETED -> pill("COMPLETED", Theme.GREEN, Theme.SOFT_GREEN);
        };
    }

    /** "SOLD OUT" or "Only N left" for a product, or null when stock is fine. */
    static JComponent stockBadge(Product p) {
        if (p.soldOut()) return pill("SOLD OUT", Theme.RED, Theme.SOFT_RED);
        if (p.lowStock()) return pill("Only " + p.stock() + " left", Theme.AMBER, Theme.SOFT_AMBER);
        return null;
    }

    /** A small summary box: caption on top, big number below. */
    static JComponent statCard(String caption, String value, Color accent) {
        JPanel c = card();
        add(c, label(caption, 11, Theme.MUTED, true));
        add(c, label(value, 20, accent, true));
        return c;
    }

    /** Green circle with a white check mark. */
    static JComponent badge() {
        JComponent c = new JComponent() {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                try {
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int w = getWidth(), h = getHeight();
                    g.setColor(Theme.GREEN);
                    g.fillOval(0, 0, w, h);
                    g.setColor(Color.WHITE);
                    g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.drawPolyline(
                            new int[]{w * 28 / 100, w * 44 / 100, w * 72 / 100},
                            new int[]{h * 52 / 100, h * 66 / 100, h * 36 / 100}, 3);
                } finally {
                    g.dispose();
                }
            }
        };
        Dimension d = new Dimension(60, 60);
        c.setPreferredSize(d);
        c.setMinimumSize(d);
        c.setMaximumSize(d);
        return c;
    }

    /** Product picture scaled to fit; shows "No photo" when there is none. */
    static JComponent photo(Product product, int height) {
        JPanel image = new JPanel() {
            @Override protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D g = (Graphics2D) graphics.create();
                try {
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    BufferedImage actual = product.photo();
                    if (actual != null) {
                        double scale = Math.min(
                                Math.max(1, getWidth() - 10) / (double) actual.getWidth(),
                                Math.max(1, getHeight() - 10) / (double) actual.getHeight());
                        int w = Math.max(1, (int) (actual.getWidth() * scale));
                        int h = Math.max(1, (int) (actual.getHeight() * scale));
                        g.drawImage(actual, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, null);
                    } else {
                        g.setColor(new Color(160, 140, 125));
                        g.setFont(Theme.sans(Font.PLAIN, 12));
                        FontMetrics fm = g.getFontMetrics();
                        String msg = "No photo";
                        g.drawString(msg, (getWidth() - fm.stringWidth(msg)) / 2,
                                (getHeight() + fm.getAscent()) / 2 - 2);
                    }
                } finally {
                    g.dispose();
                }
            }
        };
        image.setBackground(Theme.PHOTO_BG);
        image.setPreferredSize(new Dimension(150, height));
        image.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        image.getAccessibleContext().setAccessibleName(product.name() + " image");
        return image;
    }

    /** Shop name used in headers (kept here so screens do not repeat the constant). */
    static String shop() {
        return ShopInfo.NAME;
    }
}
