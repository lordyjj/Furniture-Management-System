package dlmworks.ui;

import dlmworks.furnitask.Account;
import dlmworks.furnitask.ShopInfo;
import dlmworks.furnitask.Store;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.text.JTextComponent;

public final class FurniTrackUI extends JFrame {
    // --- Core app state and screen controllers ---
    final Store store = new Store();
    final ShopScreens shop = new ShopScreens(this);
    final AdminScreens admin = new AdminScreens(this);
    final CatalogScreen shopCatalog = new CatalogScreen(this, false);
    final CatalogScreen adminCatalog = new CatalogScreen(this, true);

    Account account;
    private boolean dirty;

    public FurniTrackUI() {
        super(ShopInfo.NAME + " - FurniTrack");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                closeRequested();
            }
        });
        setMinimumSize(new Dimension(480, 560));
        setSize(560, 780);
        setLocationRelativeTo(null);
        setIconImage(Logo.icon(64));
        shop.welcome();
    }

    // --- Getters and Setters ---
    public Account getAccount() { return account; }
    public void setAccount(Account account) { this.account = account; }

    public boolean isDirty() { return dirty; }
    public void setDirty(boolean dirty) { this.dirty = dirty; }

    // --- Warns the user before closing if there are unsaved changes or cart items ---
    private void closeRequested() {
        String warning = null;
        if (dirty) warning = "You have changes that are not saved yet.";
        else if (!store.items().isEmpty()) warning = "Your cart will be emptied.";
        if (warning != null && !confirm("Close FurniTrack?", warning + " Close anyway?")) return;
        store.close();
        dispose();
        System.exit(0);
    }

    // --- Watches form inputs so closing warns about unsaved typing ---
    void trackChanges(JTextComponent... fields) {
        for (JTextComponent f : fields) Ui.watch(f, () -> setDirty(true));
    }

    // --- Builds the standard modern page layout with a highlighted header card ---
    Page page(String section, String title, String description, Runnable back) {
        setDirty(false);
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBorder(new EmptyBorder(14, 18, 12, 18));
        root.setBackground(Theme.BG);

        // --- Highlighted rounded header banner ---
        JPanel headerCard = new JPanel() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(Theme.HEADER_BG);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g.setColor(Theme.EDGE);
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                // Accent bar on the left side of the header to highlight the current screen
                g.setColor(Theme.RED);
                g.fillRoundRect(0, 0, 6, getHeight(), 6, 6);
                g.dispose();
            }
        };
        headerCard.setOpaque(false);
        headerCard.setLayout(new BoxLayout(headerCard, BoxLayout.Y_AXIS));
        headerCard.setBorder(new EmptyBorder(12, 18, 12, 16));

        // --- Top row: Back button and shop logo ---
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        if (back != null) top.add(Ui.button("Back", false, back), BorderLayout.WEST);
        top.add(Logo.brandMark(ShopInfo.NAME, 26), BorderLayout.EAST);
        top.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        Ui.add(headerCard, top);

        // --- Section pill badge (highlights where the user is) ---
       // --- Section pill badge (highlights where the user is) ---
        JComponent sectionBadge = Ui.pill(section, Theme.RED, Theme.SOFT_RED);
        Ui.add(headerCard, Ui.left(sectionBadge));
        
        // --- Main screen title ---
        JLabel heading = Ui.label(title, 26, Theme.INK, true);
        heading.setFont(Theme.serif(Font.BOLD, 26));
        Ui.add(headerCard, heading);

        // --- Subtitle / description ---
        if (description != null && !description.isBlank()) {
            Ui.add(headerCard, Ui.wrap(description));
        }

        root.add(headerCard, BorderLayout.NORTH);

        // --- Scrollable page body ---
        JPanel body = Ui.stack();
        JPanel actions = Ui.stack();
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(Theme.BG);
        wrapper.add(body, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(wrapper,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.BG);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        root.add(scroll, BorderLayout.CENTER);

        // --- Bottom action buttons and footer ---
        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        south.add(actions, BorderLayout.NORTH);
        JLabel footer = Ui.label(ShopInfo.NAME + "  ·  " + ShopInfo.ADDRESS, 10, Theme.MUTED, false);
        footer.setHorizontalAlignment(SwingConstants.CENTER);
        south.add(footer, BorderLayout.SOUTH);
        root.add(south, BorderLayout.SOUTH);

        setContentPane(root);
        revalidate();
        repaint();
        return new Page(body, actions);
    }

    // --- Shows a custom full-screen panel (used by the Welcome screen) ---
    void show(JPanel root) {
        setDirty(false);
        setContentPane(root);
        revalidate();
        repaint();
    }

    void backToStart() {
        shop.welcome();
    }

    void info(String message) {
        JOptionPane.showMessageDialog(this, message);
    }

    boolean confirm(String title, String message) {
        return JOptionPane.showConfirmDialog(this, message, title, JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION;
    }
}