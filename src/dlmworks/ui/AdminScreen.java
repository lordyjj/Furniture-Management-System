package dlmworks.ui;

import dlmworks.furnitask.Account;
import dlmworks.furnitask.Item;
import dlmworks.furnitask.Money;
import dlmworks.furnitask.Order;
import dlmworks.furnitask.Product;
import dlmworks.furnitask.Quote;
import dlmworks.furnitask.Report;
import dlmworks.furnitask.Role;
import dlmworks.furnitask.ShopInfo;
import dlmworks.furnitask.Status;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;

final class AdminScreens {
    private static final String[] PERIODS = {"Today", "Last 7 days", "This month"};

    private final FurniTrackUI ui;
    private String orderSearch = "";
    private int orderStatus = 0;   // 0 = all statuses, otherwise Status ordinal + 1
    private int reportPeriod = 1;  // 0 = Today, 1 = Last 7 days, 2 = This month

    AdminScreens(FurniTrackUI ui) {
        this.ui = ui;
    }

    // --- Getters and Setters ---
    public String getOrderSearch() { return orderSearch; }
    public void setOrderSearch(String orderSearch) { this.orderSearch = orderSearch == null ? "" : orderSearch; }

    public int getOrderStatus() { return orderStatus; }
    public void setOrderStatus(int orderStatus) { this.orderStatus = orderStatus; }

    public int getReportPeriod() { return reportPeriod; }
    public void setReportPeriod(int reportPeriod) { this.reportPeriod = reportPeriod; }

    private boolean isOwner() {
        return ui.getAccount() != null && ui.getAccount().owner();
    }

    // ========================================================
    // SIGN IN & PASSWORD RECOVERY
    // ========================================================
    void login(String username, boolean failed) {
        Page p = ui.page("ADMIN WORKSPACE", "Admin Login", failed
                ? "Couldn’t sign in. Check your username and password."
                : "Sign in to manage " + ShopInfo.NAME + "’s furniture and customer orders.",
                ui::backToStart);

        JTextField user = Ui.field(p.body(), "Username", username);
        user.setHorizontalAlignment(SwingConstants.LEFT);

        JPasswordField password = new JPasswordField();
        password.setHorizontalAlignment(SwingConstants.LEFT);
        Ui.formField(p.body(), "Password", password);

        Runnable signIn = () -> {
            char[] secret = password.getPassword();
            try {
                Account account = ui.store.login(user.getText(), secret);
                if (account == null) {
                    login(user.getText(), true);
                } else {
                    ui.setAccount(account);
                    ui.adminCatalog.reset();
                    setOrderSearch("");
                    setOrderStatus(0);
                    dashboard();
                }
            } finally {
                Arrays.fill(secret, '\0');
                password.setText("");
            }
        };
        password.addActionListener(e -> signIn.run());
        p.action(failed ? "Try again" : "Login", true, signIn);
        p.action("Forgot password", false, () -> recovery(user.getText()));
    }

    private void recovery(String username) {
        Page p = ui.page("ACCOUNT ACCESS", "Forgot Password?", "Enter your admin username.",
                () -> login(username, false));
        JTextField user = Ui.field(p.body(), "Username", username);
        user.setHorizontalAlignment(SwingConstants.LEFT);

        p.action("Request password reset", true, () -> {
            if (user.getText().isBlank()) {
                ui.info("Enter your username.");
                return;
            }
            Page done = ui.page("ACCOUNT ACCESS", "Recovery Requested",
                    "This demo does not send reset messages. Ask the shop owner to help.", null);
            done.action("Back to login", true, () -> login(user.getText(), false));
        });
    }

    // ========================================================
    // NAVIGATION BAR (shown at the bottom of admin screens)
    // ========================================================
    void nav(Page page) {
        JPanel row = new JPanel(new GridLayout(2, 3, 8, 8));
        row.setOpaque(false);
        row.add(Ui.button("Dashboard", false, this::dashboard));
        row.add(Ui.button("Inventory", false, ui.adminCatalog::show));
        row.add(Ui.button("Orders", false, this::orders));
        int fresh = (int) ui.store.quotes().stream().filter(q -> !q.handled()).count();
        row.add(Ui.button("Quotes" + (fresh > 0 ? " (" + fresh + ")" : ""), false, this::quotes));
        row.add(Ui.button("Reports", false, this::reports));
        row.add(Ui.button("Account", false, this::account));
        Ui.add(page.actions(), row);
    }

    // ========================================================
    // DASHBOARD
    // ========================================================
    void dashboard() {
        Page p = ui.page("ADMIN / DASHBOARD", "Dashboard",
                "Welcome, " + ui.getAccount().name() + "! (" + ui.getAccount().role() + ")", null);

        List<Order> orders = ui.store.orders();
        Report report = new Report(orders);
        LocalDate today = LocalDate.now();
        long open = orders.stream().filter(o -> !o.completed()).count();
        List<Product> attention = ui.store.products().stream()
                .filter(x -> x.soldOut() || x.lowStock()).toList();
        long newQuotes = ui.store.quotes().stream().filter(q -> !q.handled()).count();

        // --- Summary stat cards ---
        JPanel grid = new JPanel(new GridLayout(2, 2, 10, 10));
        grid.setOpaque(false);
        grid.add(Ui.statCard("OPEN ORDERS", String.valueOf(open), open > 0 ? Theme.AMBER : Theme.INK));
        grid.add(Ui.statCard("SALES TODAY", Money.format(report.salesFrom(today, today)), Theme.GREEN));
        grid.add(Ui.statCard("LOW OR SOLD OUT", String.valueOf(attention.size()),
                attention.isEmpty() ? Theme.INK : Theme.RED));
        grid.add(Ui.statCard("NEW QUOTE REQUESTS", String.valueOf(newQuotes),
                newQuotes > 0 ? Theme.AMBER : Theme.INK));
        p.add(grid);

        // --- Low stock / restocking alerts ---
        p.add(Ui.label("Needs restocking", 13, Theme.INK, true));
        if (attention.isEmpty()) {
            p.add(Ui.wrap("Nothing is running low. Items with " + ShopInfo.LOW_STOCK
                    + " units or fewer will appear here."));
        }
        for (Product product : attention) {
            JPanel row = Ui.card();
            JPanel top = new JPanel(new BorderLayout());
            top.setOpaque(false);
            top.add(Ui.label(product.name(), 13, Theme.INK, true), BorderLayout.WEST);
            top.add(Ui.stockBadge(product), BorderLayout.EAST);
            Ui.add(row, top);
            Ui.add(row, Ui.button("Edit " + product.id(), false, () -> edit(product)));
            p.add(row);
        }
        nav(p);
    }

    // ========================================================
    // ADD / EDIT FURNITURE
    // ========================================================
    void edit(Product product) {
        boolean editing = product != null;
        Page p = ui.page("ADMIN / INVENTORY", editing ? "Edit Furniture" : "Add Furniture",
                "The selected product photo appears in the customer catalog.", ui.adminCatalog::show);

        BufferedImage[] selected = {editing ? product.photo() : null};
        JPanel preview = Ui.stack();
        p.add(preview);
        if (editing) Ui.add(preview, Ui.photo(product, 110));

        JButton choose = Ui.button("Choose photo", false, null);
        choose.addActionListener(e -> {
            JFileChooser picker = new JFileChooser();
            picker.setFileFilter(new FileNameExtensionFilter("PNG and JPEG images", "png", "jpg", "jpeg"));
            if (picker.showOpenDialog(ui) != JFileChooser.APPROVE_OPTION) return;
            File file = picker.getSelectedFile();
            if (file.length() > 15_000_000) {
                ui.info("Choose an image smaller than 15 MB.");
                return;
            }
            choose.setEnabled(false);
            choose.setText("Loading photo…");
            new SwingWorker<BufferedImage, Void>() {
                @Override
                protected BufferedImage doInBackground() throws Exception {
                    return dlmworks.furnitask.Images.shrink(ImageIO.read(file));
                }

                @Override
                protected void done() {
                    try {
                        BufferedImage image = get();
                        if (image == null) {
                            ui.info("Choose a readable PNG or JPEG.");
                            return;
                        }
                        selected[0] = image;
                        preview.removeAll();
                        Ui.add(preview, Ui.photo(new Product("PREVIEW", "Selected photo",
                                "", "", "", "", 0, 0, image), 110));
                        preview.revalidate();
                        preview.repaint();
                    } catch (Exception ex) {
                        ui.info("Could not read that photo.");
                    } finally {
                        choose.setEnabled(true);
                        choose.setText(selected[0] == null ? "Choose photo" : "Replace photo");
                    }
                }
            }.execute();
        });
        p.add(choose);

        // --- Left-aligned input fields ---
        JTextField id = Ui.field(p.body(), "Furniture ID", editing ? product.id() : "");
        id.setEditable(!editing);
        JTextField name = Ui.field(p.body(), "Furniture name", editing ? product.name() : "");
        JTextField category = Ui.field(p.body(), "Category (Chair, Table, Window, Door, Jalousie…)",
                editing ? product.category() : "");
        JTextField material = Ui.field(p.body(), "Material", editing ? product.material() : "");
        JTextField size = Ui.field(p.body(), "Size / thickness (optional, e.g. 120 x 120 cm, 5 mm glass)",
                editing ? product.size() : "");
        JTextArea description = Ui.textArea(p.body(), "Description (optional)",
                editing ? product.description() : "", 3);
        JTextField price = Ui.field(p.body(), "Price (PHP)", editing
                ? BigDecimal.valueOf(product.cents(), 2).toPlainString() : "");
        JTextField stock = Ui.field(p.body(), "Stock", editing ? Integer.toString(product.stock()) : "0");

        for (JTextField f : new JTextField[]{id, name, category, material, size, price, stock}) {
            f.setHorizontalAlignment(SwingConstants.LEFT);
        }

        ui.trackChanges(name, category, material, size, description, price, stock);
        JLabel error = Ui.label(" ", 12, Theme.RED, true);
        p.add(error);

        p.action(editing ? "Save changes" : "Add item", true, () -> {
            if (!choose.isEnabled()) {
                error.setText("Wait for the photo to finish loading.");
                return;
            }
            try {
                long cents = new BigDecimal(price.getText().strip()).movePointRight(2).longValueExact();
                int units = Integer.parseInt(stock.getText().strip());
                ui.store.save(new Product(id.getText().strip().toUpperCase(Locale.ROOT), name.getText(),
                        category.getText(), material.getText(), size.getText(), description.getText(),
                        cents, units, selected[0]), editing);
                ui.adminCatalog.clearSearch();
                ui.adminCatalog.show();
            } catch (ArithmeticException | NumberFormatException e) {
                error.setText("Enter a valid price and a whole-number stock count.");
            } catch (IllegalArgumentException e) {
                error.setText(e.getMessage());
            }
        });

        if (editing) {
            p.action("Delete item", false, () -> {
                if (ui.confirm("Delete furniture?", "Remove " + product.name() + " from inventory and the catalog?")) {
                    ui.store.delete(product.id());
                    ui.adminCatalog.show();
                }
            });
        }
    }

    // ========================================================
    // ORDERS LIST & DETAILS
    // ========================================================
    void orders() {
        Page p = ui.page("ADMIN / ORDERS", "Customer Orders",
                "Search by order number, customer, phone or date. Filter by status.", this::dashboard);

        JTextField query = Ui.field(p.body(), "Search orders", getOrderSearch());
        query.setHorizontalAlignment(SwingConstants.LEFT);

        String[] choices = new String[Status.values().length + 1];
        choices[0] = "All statuses";
        for (Status s : Status.values()) choices[s.ordinal() + 1] = s.label();
        JComboBox<String> status = new JComboBox<>(choices);
        status.setSelectedIndex(getOrderStatus());
        p.add(status);

        JPanel results = Ui.stack();
        p.add(results);
        Runnable refresh = () -> {
            setOrderSearch(query.getText());
            setOrderStatus(status.getSelectedIndex());
            String key = getOrderSearch().strip().toLowerCase(Locale.ROOT);
            List<Order> all = ui.store.orders();
            List<Order> shown = all.stream()
                    .filter(o -> getOrderStatus() == 0 || o.status().ordinal() == getOrderStatus() - 1)
                    .filter(o -> (o.id() + " " + o.delivery().name() + " " + o.delivery().phone() + " "
                            + o.created().toLocalDate() + " " + OrderView.when(o)).toLowerCase(Locale.ROOT).contains(key))
                    .toList();
            results.removeAll();
            Ui.add(results, Ui.label(shown.size() + (shown.size() == 1 ? " order" : " orders"), 12, Theme.INK, true));
            if (all.isEmpty()) {
                Ui.add(results, Ui.wrap("No orders yet. When a customer places an order it will show up here."));
            } else if (shown.isEmpty()) {
                Ui.add(results, Ui.wrap("No orders match your search or filter."));
            }
            for (Order o : shown) Ui.add(results, orderCard(o));
            results.revalidate();
            results.repaint();
        };
        Ui.watch(query, refresh);
        status.addActionListener(e -> refresh.run());
        refresh.run();
        nav(p);
    }

    private JComponent orderCard(Order o) {
        JPanel row = Ui.card();
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(Ui.label(o.id(), 15, Theme.INK, true), BorderLayout.WEST);
        top.add(Ui.statusPill(o.status()), BorderLayout.EAST);
        Ui.add(row, top);
        Ui.add(row, Ui.wrap(o.delivery().name() + " · " + o.payment()));
        Ui.add(row, Ui.label(OrderView.when(o), 11, Theme.MUTED, false));

        // --- Thumbnail strip of ordered items ---
        JPanel strip = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        strip.setOpaque(false);
        int shown = Math.min(3, o.items().size());
        for (int i = 0; i < shown; i++) strip.add(OrderView.thumb(ui.store, o.items().get(i), 56));
        if (o.items().size() > shown) {
            strip.add(Ui.label("+" + (o.items().size() - shown) + " more", 12, Theme.INK, true));
        }
        Ui.add(row, strip);

        int units = o.items().stream().mapToInt(Item::quantity).sum();
        Ui.add(row, Ui.label(units + (units == 1 ? " item · " : " items · ") + Money.format(o.total()),
                13, Theme.GREEN, true));
        if (o.balance() > 0) {
            Ui.add(row, Ui.label("Balance due " + Money.format(o.balance()), 12, Theme.RED, true));
        }

        JPanel buttons = new JPanel(new GridLayout(1, isOwner() ? 2 : 1, 8, 0));
        buttons.setOpaque(false);
        buttons.add(Ui.button("View order", false, () -> orderDetail(o)));
        if (isOwner()) buttons.add(Ui.button("Delete", false, () -> deleteOrder(o)));
        Ui.add(row, buttons);
        return row;
    }

    private void orderDetail(Order order) {
        Page p = ui.page("ADMIN / ORDER DETAILS", order.completed() ? "Order History" : "Order in Progress",
                order.id() + " · " + order.status().label(), this::orders);
        p.add(OrderView.details(order));
        p.add(OrderView.payment(order));
        p.add(OrderView.items(ui.store, order));
        p.add(OrderView.totals(order));

        Status next = order.status().next();
        if (next != null) {
            p.action("Mark as " + next.label(), true, () -> {
                if (next == Status.COMPLETED && order.balance() > 0
                        && !ui.confirm("Balance not paid", "There is still " + Money.format(order.balance())
                                + " to collect. Mark as completed anyway?")) {
                    return;
                }
                orderDetail(ui.store.advance(order));
            });
        }
        if (order.balance() > 0) p.action("Record payment", next == null, () -> recordPayment(order));
        if (isOwner()) p.action("Delete order", false, () -> deleteOrder(order));
        p.action("Back to orders", false, this::orders);
    }

    private void recordPayment(Order order) {
        String text = JOptionPane.showInputDialog(ui, "Amount received in PHP (balance is "
                + Money.format(order.balance()) + "):", BigDecimal.valueOf(order.balance(), 2).toPlainString());
        if (text == null) return;
        try {
            long cents = new BigDecimal(text.strip()).movePointRight(2).longValueExact();
            orderDetail(ui.store.recordPayment(order, cents));
        } catch (ArithmeticException | NumberFormatException e) {
            ui.info("Enter a valid amount with at most two decimals.");
        } catch (IllegalArgumentException e) {
            ui.info(e.getMessage());
        }
    }

    private void deleteOrder(Order order) {
        if (!isOwner()) {
            ui.info("Only the owner can delete orders.");
            return;
        }
        String effect = order.completed()
                ? "This permanently removes the order record."
                : "This cancels the order and returns its items to stock.";
        if (ui.confirm("Delete " + order.id() + "?", effect)) {
            ui.store.deleteOrder(order);
            orders();
        }
    }

    // ========================================================
    // QUOTE REQUESTS
    // ========================================================
    void quotes() {
        Page p = ui.page("ADMIN / QUOTES", "Quote Requests",
                "Customers who asked for made-to-order work. Call them back with a price.", this::dashboard);
        List<Quote> quotes = ui.store.quotes();
        if (quotes.isEmpty()) {
            p.add(Ui.wrap("No quote requests yet. They appear here when a customer uses Request a quote."));
        }
        for (Quote q : quotes) {
            JPanel card = Ui.card();
            JPanel top = new JPanel(new BorderLayout());
            top.setOpaque(false);
            top.add(Ui.label(q.name(), 15, Theme.INK, true), BorderLayout.WEST);
            top.add(q.handled() ? Ui.pill("HANDLED", Theme.GREEN, Theme.SOFT_GREEN)
                    : Ui.pill("NEW", Theme.AMBER, Theme.SOFT_AMBER), BorderLayout.EAST);
            Ui.add(card, top);
            Ui.add(card, Ui.label(q.phone() + " · " + q.created().toLocalDate(), 12, Theme.MUTED, false));
            Ui.add(card, Ui.label(q.item(), 13, Theme.INK, true));
            if (!q.size().isBlank()) Ui.add(card, Ui.label("Size: " + q.size(), 12, Theme.INK, false));
            if (!q.notes().isBlank()) Ui.add(card, Ui.wrap(q.notes()));

            JPanel buttons = new JPanel(new GridLayout(1, 2, 8, 0));
            buttons.setOpaque(false);
            buttons.add(Ui.button(q.handled() ? "Mark as new" : "Mark as handled", false, () -> {
                ui.store.setQuoteHandled(q.id(), !q.handled());
                quotes();
            }));
            buttons.add(Ui.button("Delete", false, () -> {
                if (ui.confirm("Delete quote request?", "Remove the request from " + q.name() + "?")) {
                    ui.store.deleteQuote(q.id());
                    quotes();
                }
            }));
            Ui.add(card, buttons);
            p.add(card);
        }
        nav(p);
    }

    // ========================================================
    // SALES REPORT & CSV EXPORT
    // ========================================================
    void reports() {
        Page p = ui.page("ADMIN / REPORTS", "Sales Report",
                "Totals count completed orders (items plus delivery fee).", this::dashboard);
        JComboBox<String> period = new JComboBox<>(PERIODS);
        period.setSelectedIndex(getReportPeriod());
        period.addActionListener(e -> {
            setReportPeriod(period.getSelectedIndex());
            reports();
        });
        p.add(period);

        LocalDate to = LocalDate.now();
        LocalDate from = switch (getReportPeriod()) {
            case 0 -> to;
            case 1 -> to.minusDays(6);
            default -> to.withDayOfMonth(1);
        };
        Report report = new Report(ui.store.orders());
        JPanel grid = new JPanel(new GridLayout(1, 3, 10, 10));
        grid.setOpaque(false);
        grid.add(Ui.statCard("SALES", Money.format(report.salesFrom(from, to)), Theme.GREEN));
        grid.add(Ui.statCard("ORDERS", String.valueOf(report.ordersFrom(from, to)), Theme.INK));
        grid.add(Ui.statCard("UNPAID BALANCE", Money.format(report.outstandingBalance()),
                report.outstandingBalance() > 0 ? Theme.RED : Theme.INK));
        p.add(grid);

        p.add(Ui.label("Best-selling items", 13, Theme.INK, true));
        List<Report.Row> best = report.bestSellers(from, to, 5);
        if (best.isEmpty()) p.add(Ui.wrap("No completed sales in this period yet."));
        for (Report.Row r : best) {
            JPanel row = Ui.card();
            Ui.add(row, Ui.twoColumn(r.name(), r.units() + (r.units() == 1 ? " unit" : " units"), Theme.INK, true));
            Ui.add(row, Ui.label(Money.format(r.sales()), 12, Theme.GREEN, true));
            p.add(row);
        }
        p.action("Export orders to CSV", true, this::exportCsv);
        nav(p);
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("CSV file (opens in Excel)", "csv"));
        chooser.setSelectedFile(new File("furnitrack-orders-" + LocalDate.now() + ".csv"));
        if (chooser.showSaveDialog(ui) != JFileChooser.APPROVE_OPTION) return;
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".csv")) {
            file = new File(file.getParentFile(), file.getName() + ".csv");
        }
        if (file.exists() && !ui.confirm("Replace file?", file.getName() + " already exists. Replace it?")) return;
        try {
            List<Order> all = ui.store.orders();
            Files.writeString(file.toPath(), "\uFEFF" + Report.csv(all), StandardCharsets.UTF_8);
            ui.info("Exported " + all.size() + " orders to " + file.getAbsolutePath());
        } catch (IOException e) {
            ui.info("Could not save the file: " + e.getMessage());
        }
    }

    // ========================================================
    // ACCOUNT, BACKUP & LOG OUT
    // ========================================================
    void account() {
        Page p = ui.page("ADMIN / ACCOUNT", "Account",
                "Signed in as " + ui.getAccount().name() + " (" + ui.getAccount().role() + ").", this::dashboard);
        if (isOwner()) {
            p.add(Ui.label("Create staff account", 13, Theme.INK, true));
            JTextField name = Ui.field(p.body(), "Full name", "");
            JTextField user = Ui.field(p.body(), "Username", "");
            JPasswordField password = new JPasswordField(), repeat = new JPasswordField();
            name.setHorizontalAlignment(SwingConstants.LEFT);
            user.setHorizontalAlignment(SwingConstants.LEFT);
            password.setHorizontalAlignment(SwingConstants.LEFT);
            repeat.setHorizontalAlignment(SwingConstants.LEFT);

            Ui.formField(p.body(), "Password (at least 8 characters)", password);
            Ui.formField(p.body(), "Confirm password", repeat);
            JComboBox<Role> role = new JComboBox<>(Role.values());
            role.setSelectedItem(Role.STAFF);
            Ui.formField(p.body(), "Role", role);
            ui.trackChanges(name, user, password, repeat);

            p.action("Create account", true, () -> {
                char[] a = password.getPassword(), b = repeat.getPassword();
                try {
                    if (!Arrays.equals(a, b)) throw new IllegalArgumentException("Passwords do not match.");
                    ui.store.addStaff(name.getText(), user.getText(), a, (Role) role.getSelectedItem());
                    ui.info("Account created.");
                    account();
                } catch (IllegalArgumentException e) {
                    ui.info(e.getMessage());
                } finally {
                    Arrays.fill(a, '\0');
                    Arrays.fill(b, '\0');
                    password.setText("");
                    repeat.setText("");
                }
            });

            p.add(Ui.label("Accounts", 13, Theme.INK, true));
            for (Account a : ui.store.accounts()) {
                p.add(Ui.wrap(a.name() + " (" + a.username() + ") · " + a.role()));
            }
            p.action("Create backup", false, this::backup);
        } else {
            p.add(Ui.wrap("Only the owner can create accounts, delete orders or make backups."));
        }
        p.action("Log out", false, () -> {
            if (ui.confirm("Log out of " + ShopInfo.NAME + "?", "You will return to the start screen.")) {
                ui.setAccount(null);
                ui.backToStart();
            }
        });
        nav(p);
    }

    private void backup() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose a folder for the backup");
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showSaveDialog(ui) != JFileChooser.APPROVE_OPTION) return;
        try {
            Path saved = ui.store.backup(chooser.getSelectedFile().toPath());
            ui.info("Backup saved:\n" + saved.toAbsolutePath());
        } catch (IllegalStateException e) {
            ui.info(e.getMessage());
        }
    }
}