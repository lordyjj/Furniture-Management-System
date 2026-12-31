package dlmworks.ui;

import dlmworks.furnitask.Item;
import dlmworks.furnitask.Money;
import dlmworks.furnitask.Order;
import dlmworks.furnitask.Product;
import dlmworks.furnitask.ShopInfo;
import dlmworks.furnitask.Store;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

final class OrderView {
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a");

    private OrderView() {}

    static String when(Order o) {
        return o.created().format(WHEN);
    }

    // --- Order number, status pill, delivery info, and seller info ---
    static JComponent details(Order order) {
        JPanel details = Ui.card();
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(Ui.label("ORDER " + order.id(), 12, Theme.RED, true), BorderLayout.WEST);
        top.add(Ui.statusPill(order.status()), BorderLayout.EAST);
        Ui.add(details, top);
        Ui.add(details, Ui.label(when(order), 12, Theme.MUTED, false));
        Ui.add(details, new JSeparator());
        Ui.add(details, Ui.label("DELIVER TO", 10, Theme.MUTED, true));
        Ui.add(details, Ui.label(order.delivery().name(), 15, Theme.INK, true));
        Ui.add(details, Ui.label(order.delivery().phone(), 13, Theme.INK, false));
        Ui.add(details, Ui.wrap(order.delivery().address()));
        Ui.add(details, new JSeparator());
        Ui.add(details, Ui.label("SOLD BY", 10, Theme.MUTED, true));
        Ui.add(details, Ui.label(ShopInfo.NAME, 13, Theme.INK, true));
        Ui.add(details, Ui.label("Questions? Call " + ShopInfo.PHONES, 12, Theme.MUTED, false));
        return details;
    }

    // --- Modern payment card with highlighted status pill ---
    static JComponent payment(Order order) {
        JPanel card = Ui.card();
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(Ui.label("PAYMENT DETAILS", 11, Theme.RED, true), BorderLayout.WEST);

        boolean fullyPaid = order.balance() == 0;
        Color fg = fullyPaid ? Theme.GREEN : (order.paid() > 0 ? Theme.AMBER : Theme.RED);
        Color bg = fullyPaid ? Theme.SOFT_GREEN : (order.paid() > 0 ? Theme.SOFT_AMBER : Theme.SOFT_RED);
        header.add(Ui.pill(order.paymentStatus().toUpperCase(), fg, bg), BorderLayout.EAST);

        Ui.add(card, header);
        Ui.add(card, Ui.label(order.payment(), 14, Theme.INK, true));
        Ui.add(card, new JSeparator());
        Ui.add(card, Ui.twoColumn("Amount Paid", Money.format(order.paid()), Theme.GREEN, true));
        Ui.add(card, Ui.twoColumn("Balance Due", Money.format(order.balance()),
                order.balance() > 0 ? Theme.RED : Theme.INK, true));
        long down = order.downPayment();
        if (down > 0 && order.paid() < down) {
            Ui.add(card, Ui.wrap("50% down payment of " + Money.format(down) + " is required."));
        }
        return card;
    }

    // --- List of purchased items with thumbnails ---
    static JComponent items(Store store, Order order) {
        JPanel items = Ui.card();
        Ui.add(items, Ui.label("ITEMS ORDERED", 11, Theme.RED, true));
        List<Item> list = order.items();
        for (int i = 0; i < list.size(); i++) {
            Ui.add(items, itemRow(store, list.get(i)));
            if (i < list.size() - 1) Ui.add(items, new JSeparator());
        }
        return items;
    }

    // --- Subtotal, delivery fee, and rounded red grand total banner ---
    static JComponent totals(Order order) {
        JPanel box = Ui.stack();
        JPanel lines = Ui.card();
        Ui.add(lines, Ui.twoColumn("Items", Money.format(order.subtotal()), Theme.INK, false));
        Ui.add(lines, Ui.twoColumn("Delivery Fee",
                order.fee() == 0 ? "Free" : Money.format(order.fee()), Theme.INK, false));
        Ui.add(box, lines);

        JPanel total = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(Theme.RED);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g.dispose();
            }
        };
        total.setOpaque(false);
        total.setBorder(new EmptyBorder(14, 18, 14, 18));
        total.add(Ui.label("GRAND TOTAL", 12, Color.WHITE, true), BorderLayout.WEST);
        total.add(Ui.label(Money.format(order.total()), 22, Color.WHITE, true), BorderLayout.EAST);
        Ui.add(box, total);
        return box;
    }

    // --- One receipt line: photo thumbnail, name, qty x price, subtotal ---
    static JComponent itemRow(Store store, Item item) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(6, 0, 6, 0));
        row.add(thumb(store, item, 64), BorderLayout.WEST);

        JPanel text = Ui.stack();
        Ui.add(text, Ui.label(item.product().name(), 14, Theme.INK, true));
        Ui.add(text, Ui.label(item.quantity() + " × " + Money.format(item.product().cents()), 12, Theme.MUTED, false));
        Ui.add(text, Ui.label(item.product().category() + " · " + item.product().material(), 11, Theme.MUTED, false));

        JPanel middle = new JPanel(new GridBagLayout());
        middle.setOpaque(false);
        GridBagConstraints left = new GridBagConstraints();
        left.anchor = GridBagConstraints.WEST;
        left.weightx = 1;
        middle.add(text, left);
        row.add(middle, BorderLayout.CENTER);

        row.add(Ui.label(Money.format(item.subtotal()), 14, Theme.INK, true), BorderLayout.EAST);
        return row;
    }

    // --- Rounded square product thumbnail ---
    static JComponent thumb(Store store, Item item, int size) {
        Product p = item.product();
        BufferedImage live = store.photoOf(p.id());
        JComponent image = Ui.photo(live == null ? p : p.withPhoto(live), size);
        Dimension d = new Dimension(size, size);
        image.setPreferredSize(d);
        image.setMinimumSize(d);
        image.setMaximumSize(d);
        image.setBorder(BorderFactory.createLineBorder(Theme.EDGE, 1, true));
        return image;
    }
}