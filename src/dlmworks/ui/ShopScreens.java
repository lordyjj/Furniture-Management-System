// ============================================================
// File: ShopScreens.java
// Purpose: Customer screens — welcome, product details, cart
//          (with product photos), checkout, 50% installment payment
//          confirmation, receipt, and quote request.
// ============================================================
package dlmworks.ui;

import dlmworks.furnitask.Delivery;
import dlmworks.furnitask.Item;
import dlmworks.furnitask.Money;
import dlmworks.furnitask.Order;
import dlmworks.furnitask.Product;
import dlmworks.furnitask.ShopInfo;
import dlmworks.furnitask.Store;
import java.awt.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.text.JTextComponent;

final class ShopScreens {
    private static final String[] ADDRESS = {
        "Customer name", "Contact number", "House / unit number", "Street",
        "Barangay", "Municipality / city", "Province", "ZIP code"
    };
    private static final int MUNICIPALITY = 5, ZIP = 7;

    private final FurniTrackUI ui;
    private final String[] delivery = new String[ADDRESS.length];
    private String payment = ShopInfo.PAY_COD;
    private final String[] quoteDraft = new String[5];

    ShopScreens(FurniTrackUI ui) {
        this.ui = ui;
    }

    // --- Getters and Setters ---
    public String getPayment() { return payment; }
    public void setPayment(String payment) { this.payment = payment; }

    // --- Welcome screen with centered brand card ---
    void welcome() {
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(24, 28, 22, 28));

        JPanel brand = Ui.stack();
        Ui.centered(brand, Logo.component(ShopInfo.NAME, 98), 16);

        JLabel name = Ui.label(ShopInfo.NAME, 30, Theme.RED, true);
        name.setFont(Theme.serif(Font.BOLD, 30));
        Ui.centered(brand, name, 6);
        Ui.centered(brand, Ui.pill(ShopInfo.TAGLINE, Theme.INK, Theme.PHOTO_BG), 14);

        JPanel rule = new JPanel();
        rule.setBackground(Theme.RED);
        Dimension line = new Dimension(44, 3);
        rule.setPreferredSize(line);
        rule.setMinimumSize(line);
        rule.setMaximumSize(line);
        Ui.centered(brand, rule, 14);

        Ui.centered(brand, Ui.label("Browse our furniture or sign in to manage the shop.", 13, Theme.MUTED, false), 26);

        JPanel actions = Ui.stack();
        Ui.add(actions, Ui.button("Browse furniture", true, ui.shopCatalog::show));
        Ui.add(actions, Ui.button("Request a quote", false, this::quote));
        Ui.add(actions, Ui.button("Admin login", false, () -> ui.admin.login("", false)));
        Dimension box = new Dimension(270, 138);
        actions.setPreferredSize(box);
        actions.setMinimumSize(box);
        actions.setMaximumSize(box);
        Ui.centered(brand, actions, 0);

        JPanel middle = new JPanel(new GridBagLayout());
        middle.setOpaque(false);
        middle.add(brand);
        root.add(middle, BorderLayout.CENTER);

        JPanel bottom = Ui.stack();
        Ui.centered(bottom, Ui.label("Contact us: " + ShopInfo.PHONES, 11, Theme.MUTED, false), 3);
        Ui.centered(bottom, Ui.label(ShopInfo.ADDRESS, 11, Theme.MUTED, false), 0);
        root.add(bottom, BorderLayout.SOUTH);
        ui.show(root);
    }

    // --- Product details screen with left-aligned rounded quantity control ---
    void detail(Product product) {
        Product current = ui.store.has(product.id()) ? ui.store.products().stream()
                .filter(x -> x.id().equals(product.id())).findFirst().orElse(product) : product;
        Page p = ui.page(current.id() + " / " + current.category(), current.name(),
                current.material() + " · " + current.stock() + " in stock", ui.shopCatalog::show);

        JPanel photoCard = Ui.card();
        Ui.add(photoCard, Ui.photo(current, 215));
        JComponent badge = Ui.stockBadge(current);
        if (badge != null) Ui.add(photoCard, Ui.left(badge));
        Ui.add(photoCard, Ui.label(Money.format(current.cents()), 24, Theme.RED, true));
        if (!current.size().isBlank()) Ui.add(photoCard, Ui.label("Size: " + current.size(), 13, Theme.INK, false));
        if (!current.description().isBlank()) Ui.add(photoCard, Ui.wrap(current.description()));
        p.add(photoCard);

        int available = current.stock() - ui.store.quantity(current.id());
        if (available <= 0) {
            p.add(Ui.wrap(current.soldOut()
                    ? "Sold out. Request a quote if you need this made to order."
                    : "No more units are available to add to the cart."));
        } else {
            JSpinner quantity = new JSpinner(new SpinnerNumberModel(1, 1, available, 1));
            // Align quantity number on the left side and round the border
            if (quantity.getEditor() instanceof JSpinner.DefaultEditor ed) {
                ed.getTextField().setHorizontalAlignment(SwingConstants.LEFT);
                ed.getTextField().setBorder(new EmptyBorder(6, 10, 6, 10));
            }
            quantity.setBorder(BorderFactory.createLineBorder(Theme.EDGE, 1, true));
            quantity.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel qtyCard = Ui.card();
            Ui.add(qtyCard, Ui.label("Quantity", 13, Theme.INK, true));
            Ui.add(qtyCard, quantity);
            JLabel subtotal = Ui.label("Subtotal: " + Money.format(current.cents()), 15, Theme.GREEN, true);
            quantity.addChangeListener(e -> subtotal.setText(
                    "Subtotal: " + Money.format(current.cents() * (int) quantity.getValue())));
            Ui.add(qtyCard, subtotal);
            p.add(qtyCard);

            p.action("Add to cart", true, () -> {
                try {
                    quantity.commitEdit();
                    ui.store.addToCart(current.id(), (int) quantity.getValue());
                    cart();
                } catch (java.text.ParseException | IllegalArgumentException e) {
                    ui.info("Enter an available quantity.");
                }
            });
        }
        p.action("View cart", false, this::cart);
        if (current.soldOut()) p.action("Request a quote", false, this::quote);
    }

    // --- Shopping cart screen showing the photo thumbnail of every added item ---
    void cart() {
        List<Item> items = ui.store.items();
        Page p = ui.page("YOUR SELECTION",
                items.isEmpty() ? "Your cart is empty" : "Shopping Cart",
                items.isEmpty() ? "Add furniture from the catalog to start an order."
                        : "Review your items before checkout. Delivery fee is added next.",
                ui.shopCatalog::show);

        for (Item item : items) {
            JPanel row = Ui.card();
            JPanel content = new JPanel(new BorderLayout(12, 0));
            content.setOpaque(false);

            // Show item image thumbnail on the left
            content.add(OrderView.thumb(ui.store, item, 72), BorderLayout.WEST);

            // Item name, quantity, unit price, and subtotal
            JPanel info = Ui.stack();
            Ui.add(info, Ui.label(item.product().name(), 15, Theme.INK, true));
            Ui.add(info, Ui.label(item.quantity() + " × " + Money.format(item.product().cents()), 12, Theme.MUTED, false));
            Ui.add(info, Ui.label("Subtotal: " + Money.format(item.subtotal()), 14, Theme.GREEN, true));
            content.add(info, BorderLayout.CENTER);

            Ui.add(row, content);
            Ui.add(row, Ui.button("Remove item", false, () -> {
                if (ui.confirm("Remove item?", "Remove " + item.product().name() + " from your cart?")) {
                    ui.store.remove(item.product().id());
                    cart();
                }
            }));
            p.add(row);
        }

        if (!items.isEmpty()) {
            JPanel totalCard = Ui.card();
            Ui.add(totalCard, Ui.twoColumn("Items Total", Money.format(ui.store.total()), Theme.RED, true));
            p.add(totalCard);
            p.action("Place order", true, () -> customer(null));
        }
        p.action("Continue shopping", false, ui.shopCatalog::show);
    }

    // --- Checkout step 1: Customer delivery details ---
    private void customer(String error) {
        Page p = ui.page("CHECKOUT · 1 OF 2",
                error == null ? "Customer Information" : "Check your details",
                error == null ? "Enter your contact and delivery details." : error, this::cart);

        List<Supplier<String>> reads = new ArrayList<>();
        for (int i = 0; i < ADDRESS.length; i++) {
            if (i == MUNICIPALITY) {
                JComboBox<String> towns = new JComboBox<>(ShopInfo.municipalities().toArray(new String[0]));
                towns.setEditable(true);
                towns.setSelectedItem(delivery[i] == null ? "" : delivery[i]);
                Ui.formField(p.body(), ADDRESS[i], towns);
                JTextComponent editor = (JTextComponent) towns.getEditor().getEditorComponent();
            if (editor instanceof JTextField tf) {
                tf.setHorizontalAlignment(SwingConstants.LEFT);
                }
                ui.trackChanges(editor);
                reads.add(() -> String.valueOf(towns.getEditor().getItem()));
            } else {
                JTextField f = Ui.field(p.body(), ADDRESS[i], delivery[i]);
                f.setHorizontalAlignment(SwingConstants.LEFT);
                ui.trackChanges(f);
                reads.add(f::getText);
            }
        }
        p.action("Continue to payment", true, () -> {
            for (int i = 0; i < delivery.length; i++) delivery[i] = reads.get(i).get().strip();
            if (Arrays.stream(delivery).anyMatch(String::isBlank)) {
                customer("Complete all required fields.");
                return;
            }
            if (!Store.validPhone(delivery[1]) || !delivery[ZIP].matches("[0-9]{4}")) {
                customer("Enter a valid contact number and a four-digit ZIP code.");
                return;
            }
            if (Arrays.stream(delivery).anyMatch(s -> s.length() > 80)) {
                customer("Each answer must be 80 characters or fewer.");
                return;
            }
            review();
        });
    }

    // --- Checkout step 2: Modern payment & order review ---
    private void review() {
        Delivery address = new Delivery(delivery[0], delivery[1],
                String.join(", ", Arrays.copyOfRange(delivery, 2, 8)));
        long fee = ShopInfo.feeFor(delivery[MUNICIPALITY]);
        long total = ui.store.total() + fee;
        long downAmount = (total + 1) / 2;

        Page p = ui.page("CHECKOUT · 2 OF 2", "Payment & Review",
                "Deliver to " + address.name() + " · " + address.address(), () -> customer(null));

        // --- Modern payment method card ---
        JPanel payCard = Ui.card();
        Ui.add(payCard, Ui.label("PAYMENT METHOD", 11, Theme.RED, true));
        JComboBox<String> methods = new JComboBox<>(new String[]{
            ShopInfo.PAY_COD, ShopInfo.PAY_ONLINE, ShopInfo.PAY_DOWN
        });
        methods.setSelectedItem(getPayment());
        Ui.add(payCard, methods);
        JTextArea explanation = Ui.wrap(explain(total));
        Ui.add(payCard, explanation);
        p.add(payCard);

        // --- Order summary card with item thumbnails ---
        JPanel summary = Ui.card();
        Ui.add(summary, Ui.label("ORDER SUMMARY", 11, Theme.RED, true));
        for (Item item : ui.store.items()) {
            Ui.add(summary, OrderView.itemRow(ui.store, item));
        }
        p.add(summary);

        // --- Totals highlight bar ---
        JPanel totalsCard = Ui.card();
        Ui.add(totalsCard, Ui.twoColumn("Items Subtotal", Money.format(ui.store.total()), Theme.INK, false));
        Ui.add(totalsCard, Ui.twoColumn("Delivery Fee (" + delivery[MUNICIPALITY] + ")",
                fee == 0 ? "Free" : Money.format(fee), Theme.INK, false));
        Ui.add(totalsCard, new JSeparator());
        Ui.add(totalsCard, Ui.twoColumn("Total Amount", Money.format(total), Theme.RED, true));
        p.add(totalsCard);

        JButton confirmBtn = p.action(buttonText(total, downAmount), true, () -> {
            // --- Require 50% down payment FIRST if installment is chosen ---
            if (ShopInfo.PAY_DOWN.equals(getPayment())) {
                boolean paidNow = ui.confirm(
                        "50% Down Payment Required",
                        "Installment requires a 50% down payment of " + Money.format(downAmount)
                                + " before placing your order.\n\nConfirm that you are paying "
                                + Money.format(downAmount) + " now?");
                if (!paidNow) return;
            }
            try {
                Order order = ui.store.placeOrder(address, getPayment(), fee);
                if (ShopInfo.PAY_DOWN.equals(getPayment())) {
                    order = ui.store.recordPayment(order, downAmount);
                }
                setPayment(ShopInfo.PAY_COD);
                Arrays.fill(delivery, null);
                receipt(order);
            } catch (IllegalArgumentException e) {
                ui.info(e.getMessage());
            }
        });

        methods.addActionListener(e -> {
            setPayment((String) methods.getSelectedItem());
            explanation.setText(explain(total));
            confirmBtn.setText(buttonText(total, downAmount));
        });

        p.action("Edit delivery details", false, () -> customer(null));
    }

    private String buttonText(long total, long downAmount) {
        if (ShopInfo.PAY_DOWN.equals(getPayment())) {
            return "Pay 50% Now (" + Money.format(downAmount) + ") & Confirm";
        }
        return "Confirm order · " + Money.format(total);
    }

    private String explain(long total) {
        if (ShopInfo.PAY_ONLINE.equals(getPayment())) {
            return "Demo only: no real online payment is collected.";
        }
        if (ShopInfo.PAY_DOWN.equals(getPayment())) {
            return "50% installment selected: Pay " + Money.format((total + 1) / 2)
                    + " now to place your order. The remaining balance is due on delivery.";
        }
        return "Pay the full amount in cash when your furniture is delivered.";
    }

    // --- Modern order receipt screen ---
    private void receipt(Order order) {
        Page p = ui.page("ORDER RECEIPT", "Order Successful!",
                order.id() + " · " + order.status().label(), ui.shopCatalog::show);
        String first = order.delivery().name().strip().split("\\s+")[0];

        JPanel hero = new JPanel(new BorderLayout(14, 0));
        hero.setBackground(Theme.SOFT_GREEN);
        hero.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.GREEN, 1, true),
                new EmptyBorder(16, 16, 16, 16)));
        hero.add(Ui.badge(), BorderLayout.WEST);

        JPanel message = Ui.stack();
        Ui.add(message, Ui.label("Thank you, " + first + "!", 19, Theme.GREEN, true));
        Ui.add(message, Ui.label("Your order with " + ShopInfo.NAME + " is confirmed.", 13, Theme.INK, false));
        Ui.add(message, Ui.label("We will contact " + order.delivery().phone()
                + " to arrange delivery.", 12, Theme.MUTED, false));
        hero.add(message, BorderLayout.CENTER);
        p.add(hero);

        p.add(OrderView.details(order));
        p.add(OrderView.payment(order));
        p.add(OrderView.items(ui.store, order));
        p.add(OrderView.totals(order));
        p.action("Back to catalog", true, ui.shopCatalog::show);
    }

    // --- Custom / made-to-order quote request screen ---
    void quote() {
        Page p = ui.page("MADE TO ORDER", "Request a Quote",
                "Tell us what you need and the size. We will contact you with a price.", ui::backToStart);
        JTextField name = Ui.field(p.body(), "Your name", quoteDraft[0]);
        JTextField phone = Ui.field(p.body(), "Contact number", quoteDraft[1]);
        JTextField item = Ui.field(p.body(), "What do you need? (e.g. sliding window, cabinet)", quoteDraft[2]);
        JTextField size = Ui.field(p.body(), "Size (width x height, thickness)", quoteDraft[3]);
        JTextArea notes = Ui.textArea(p.body(), "Notes (optional)", quoteDraft[4], 4);
        for (JTextField f : new JTextField[]{name, phone, item, size}) f.setHorizontalAlignment(SwingConstants.LEFT);
        ui.trackChanges(name, phone, item, size, notes);

        JLabel error = Ui.label(" ", 12, Theme.RED, true);
        p.add(error);
        p.action("Send request", true, () -> {
            try {
                ui.store.addQuote(name.getText(), phone.getText(), item.getText(), size.getText(), notes.getText());
                Arrays.fill(quoteDraft, null);
                Page done = ui.page("MADE TO ORDER", "Request Sent",
                        "Thank you! We will call " + phone.getText().strip() + " with your quote.", null);
                done.action("Back to start", true, ui::backToStart);
            } catch (IllegalArgumentException e) {
                quoteDraft[0] = name.getText();
                quoteDraft[1] = phone.getText();
                quoteDraft[2] = item.getText();
                quoteDraft[3] = size.getText();
                quoteDraft[4] = notes.getText();
                error.setText(e.getMessage());
            }
        });
    }
}