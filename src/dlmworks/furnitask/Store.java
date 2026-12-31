package dlmworks.furnitask;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.imageio.ImageIO;

/**
 * All shop data and business rules. The UI never touches the database directly.
 * Data is kept in memory and written through to MySQL on every change.
 */
public final class Store {
    private record Staff(String name, Role role, byte[] salt, byte[] hash) {}

    private interface Work {
        void run() throws SQLException;
    }

    /** XAMPP's MySQL. The database is created automatically if it does not exist. */
    private static final String DB_URL =
            "jdbc:mysql://localhost:3306/furnitrack?createDatabaseIfNotExist=true";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = ""; // XAMPP default

    // Input limits
    private static final int MAX_NAME = 80, MAX_ADDRESS = 250, MAX_NOTES = 1000, MAX_DESCRIPTION = 500;

    private final Connection db;
    private final Map<String, Product> inventory = new LinkedHashMap<>();
    private final Map<String, Integer> cart = new LinkedHashMap<>();
    private final Map<String, Order> orders = new LinkedHashMap<>();
    private final Map<Integer, Quote> quotes = new LinkedHashMap<>();
    private final Map<String, Staff> staff = new LinkedHashMap<>();

    public Store() {
        this(DB_URL);
    }

    public Store(String url) {
        try {
            db = DriverManager.getConnection(url, DB_USER, DB_PASSWORD);
        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Could not open the database. Is MySQL started in XAMPP? " + e.getMessage(), e);
        }
        try {
            createTables();
            if (isNewDatabase()) seedDatabase();
            else load();
        } catch (SQLException e) {
            throw new IllegalStateException("Could not set up the database: " + e.getMessage(), e);
        }
    }

    public void close() {
        try {
            db.close();
        } catch (SQLException ignored) {
            // closing on exit; nothing useful to do
        }
    }

    /* ---------- database setup ---------- */

    private void createTables() throws SQLException {
        try (Statement s = db.createStatement()) {
            s.execute("""
                CREATE TABLE IF NOT EXISTS products (
                    seq INT NOT NULL AUTO_INCREMENT UNIQUE,
                    id VARCHAR(20) COLLATE utf8mb4_bin PRIMARY KEY,
                    name VARCHAR(80) NOT NULL,
                    category VARCHAR(30) NOT NULL,
                    material VARCHAR(40) NOT NULL,
                    size VARCHAR(60) NOT NULL DEFAULT '',
                    description VARCHAR(500) NOT NULL DEFAULT '',
                    cents BIGINT NOT NULL,
                    stock INT NOT NULL,
                    photo LONGBLOB
                ) DEFAULT CHARSET=utf8mb4""");
            s.execute("""
                CREATE TABLE IF NOT EXISTS orders (
                    seq INT AUTO_INCREMENT PRIMARY KEY,
                    id VARCHAR(20) NOT NULL UNIQUE,
                    customer VARCHAR(80) NOT NULL,
                    phone VARCHAR(30) NOT NULL,
                    address VARCHAR(250) NOT NULL,
                    payment VARCHAR(100) NOT NULL,
                    total BIGINT NOT NULL,
                    completed INT NOT NULL DEFAULT 0,
                    fee BIGINT NOT NULL DEFAULT 0,
                    paid BIGINT NOT NULL DEFAULT 0,
                    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
                    created VARCHAR(30) NOT NULL DEFAULT ''
                ) DEFAULT CHARSET=utf8mb4""");
            s.execute("""
                CREATE TABLE IF NOT EXISTS order_items (
                    line_no INT AUTO_INCREMENT PRIMARY KEY,
                    order_id VARCHAR(20) NOT NULL,
                    product_id VARCHAR(20) NOT NULL,
                    name VARCHAR(80) NOT NULL,
                    category VARCHAR(30) NOT NULL,
                    material VARCHAR(40) NOT NULL,
                    cents BIGINT NOT NULL,
                    quantity INT NOT NULL
                ) DEFAULT CHARSET=utf8mb4""");
            s.execute("""
                CREATE TABLE IF NOT EXISTS staff (
                    username VARCHAR(30) PRIMARY KEY,
                    name VARCHAR(60) NOT NULL,
                    salt VARBINARY(16) NOT NULL,
                    hash VARBINARY(32) NOT NULL,
                    role VARCHAR(20) NOT NULL DEFAULT 'OWNER'
                ) DEFAULT CHARSET=utf8mb4""");
            s.execute("""
                CREATE TABLE IF NOT EXISTS quotes (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    customer VARCHAR(80) NOT NULL,
                    phone VARCHAR(30) NOT NULL,
                    item VARCHAR(100) NOT NULL,
                    size VARCHAR(60) NOT NULL,
                    notes VARCHAR(1000) NOT NULL,
                    created VARCHAR(30) NOT NULL,
                    handled INT NOT NULL DEFAULT 0
                ) DEFAULT CHARSET=utf8mb4""");
        }
    }

    /** The first run is the one with no staff account yet. */
    private boolean isNewDatabase() throws SQLException {
        try (Statement s = db.createStatement();
             ResultSet r = s.executeQuery("SELECT COUNT(*) FROM staff")) {
            return r.next() && r.getInt(1) == 0;
        }
    }

    /** First run only: fills the empty database with the demo data. */
    private void seedDatabase() throws SQLException {
        db.setAutoCommit(false);
        try {
            seed("F001", "Wooden Dining Table", "Table", "Mahogany", "", 8500, 8);
            seed("F002", "Office Chair", "Chair", "Plastic", "", 1500, 20);
            seed("F003", "Wooden Cabinet", "Cabinet", "Narra", "", 12000, 5);
            seed("F004", "Living Room Sofa", "Sofa", "Fabric", "", 15000, 8);
            seed("F005", "Study Table", "Table", "Plywood", "", 4500, 12);
            seed("F006", "Wooden Bed Frame", "Bed", "Acacia", "", 10000, 7);
            seed("F007", "Aluminum Sliding Window", "Window", "Aluminum & Glass", "120 x 120 cm, 5 mm glass", 4800, 10);
            seed("F008", "Glass Swing Door", "Door", "Aluminum & Glass", "80 x 210 cm, 6 mm glass", 9500, 4);
            seed("F009", "Jalousie Window", "Jalousie", "Aluminum & Glass", "60 x 120 cm", 2800, 2);
            Delivery demo = new Delivery(
                    "Sample customer", "09171234567", "32 Mabini Street, Bacoor, Cavite 4102"
            );
            LocalDateTime now = LocalDateTime.now().withNano(0);
            Order first = new Order("ORD-001", demo, ShopInfo.PAY_ONLINE,
                    List.of(new Item(inventory.get("F001"), 2)), 0, 1_700_000, Status.COMPLETED, now.minusDays(2));
            Order second = new Order("ORD-002", demo, ShopInfo.PAY_COD,
                    List.of(new Item(inventory.get("F002"), 15), new Item(inventory.get("F004"), 1)),
                    0, 0, Status.PENDING, now);
            for (Order o : List.of(first, second)) {
                orders.put(o.id(), o);
                insertOrder(o);
            }
            char[] demoPassword = "admin123".toCharArray();
            try {
                addStaff("Store Admin", "admin", demoPassword, Role.OWNER);
            } finally {
                Arrays.fill(demoPassword, '\0');
            }
            db.commit();
        } catch (SQLException | RuntimeException e) {
            db.rollback();
            inventory.clear();
            orders.clear();
            staff.clear();
            throw e;
        } finally {
            db.setAutoCommit(true);
        }
    }

    private void seed(String id, String name, String category, String material, String size,
                      int pesos, int stock) throws SQLException {
        Product p = new Product(id, name, category, material, size, "", pesos * 100L, stock, null);
        inventory.put(id, p);
        upsertProduct(p);
    }

    /** Later runs: read everything saved from the database into memory. */
    private void load() throws SQLException {
        try (Statement s = db.createStatement();
             ResultSet r = s.executeQuery(
                     "SELECT id, name, category, material, size, description, cents, stock, photo "
                             + "FROM products ORDER BY seq")) {
            while (r.next()) {
                Product p = new Product(r.getString(1), r.getString(2), r.getString(3), r.getString(4),
                        r.getString(5), r.getString(6), r.getLong(7), r.getInt(8), decode(r.getBytes(9)));
                inventory.put(p.id(), p);
            }
        }
        List<Object[]> headers = new ArrayList<>();
        try (Statement s = db.createStatement();
             ResultSet r = s.executeQuery(
                     "SELECT id, customer, phone, address, payment, fee, paid, status, created "
                             + "FROM orders ORDER BY seq")) {
            while (r.next()) {
                headers.add(new Object[]{r.getString(1), r.getString(2), r.getString(3), r.getString(4),
                        r.getString(5), r.getLong(6), r.getLong(7), r.getString(8), r.getString(9)});
            }
        }
        for (Object[] h : headers) {
            String id = (String) h[0];
            Order order = new Order(id, new Delivery((String) h[1], (String) h[2], (String) h[3]),
                    (String) h[4], loadItems(id), (Long) h[5], (Long) h[6],
                    parseStatus((String) h[7]), parseTime((String) h[8]));
            orders.put(id, order);
        }
        try (Statement s = db.createStatement();
             ResultSet r = s.executeQuery(
                     "SELECT id, customer, phone, item, size, notes, created, handled FROM quotes ORDER BY id")) {
            while (r.next()) {
                Quote q = new Quote(r.getInt(1), r.getString(2), r.getString(3), r.getString(4),
                        r.getString(5), r.getString(6), parseTime(r.getString(7)), r.getInt(8) != 0);
                quotes.put(q.id(), q);
            }
        }
        try (Statement s = db.createStatement();
             ResultSet r = s.executeQuery("SELECT username, name, salt, hash, role FROM staff")) {
            while (r.next()) {
                staff.put(r.getString(1), new Staff(r.getString(2), parseRole(r.getString(5)),
                        r.getBytes(3), r.getBytes(4)));
            }
        }
    }

    private static Status parseStatus(String text) {
        try {
            return Status.valueOf(text);
        } catch (RuntimeException e) {
            return Status.PENDING;
        }
    }

    private static Role parseRole(String text) {
        try {
            return Role.valueOf(text);
        } catch (RuntimeException e) {
            return Role.STAFF;
        }
    }

    private static LocalDateTime parseTime(String text) {
        try {
            return LocalDateTime.parse(text);
        } catch (RuntimeException e) {
            return LocalDateTime.now().withNano(0);
        }
    }

    private List<Item> loadItems(String orderId) throws SQLException {
        List<Item> items = new ArrayList<>();
        try (PreparedStatement ps = db.prepareStatement(
                "SELECT product_id, name, category, material, cents, quantity "
                        + "FROM order_items WHERE order_id = ? ORDER BY line_no")) {
            ps.setString(1, orderId);
            try (ResultSet r = ps.executeQuery()) {
                while (r.next()) {
                    Product p = new Product(r.getString(1), r.getString(2), r.getString(3),
                            r.getString(4), "", "", r.getLong(5), 0, null);
                    items.add(new Item(p, r.getInt(6)));
                }
            }
        }
        return items;
    }

    /* ---------- low-level writes ---------- */

    private void upsertProduct(Product p) throws SQLException {
        try (PreparedStatement ps = db.prepareStatement("""
                INSERT INTO products (id, name, category, material, size, description, cents, stock, photo)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    name = VALUES(name), category = VALUES(category), material = VALUES(material),
                    size = VALUES(size), description = VALUES(description),
                    cents = VALUES(cents), stock = VALUES(stock), photo = VALUES(photo)
                """)) {
            ps.setString(1, p.id());
            ps.setString(2, p.name());
            ps.setString(3, p.category());
            ps.setString(4, p.material());
            ps.setString(5, p.size());
            ps.setString(6, p.description());
            ps.setLong(7, p.cents());
            ps.setInt(8, p.stock());
            byte[] photo = encode(p.photo());
            if (photo == null) ps.setNull(9, Types.BLOB);
            else ps.setBytes(9, photo);
            ps.executeUpdate();
        }
    }

    private void updateStock(String id, int stock) throws SQLException {
        try (PreparedStatement ps = db.prepareStatement("UPDATE products SET stock = ? WHERE id = ?")) {
            ps.setInt(1, stock);
            ps.setString(2, id);
            ps.executeUpdate();
        }
    }

    private void deleteProduct(String id) throws SQLException {
        try (PreparedStatement ps = db.prepareStatement("DELETE FROM products WHERE id = ?")) {
            ps.setString(1, id);
            ps.executeUpdate();
        }
    }

    private void insertOrder(Order o) throws SQLException {
        try (PreparedStatement ps = db.prepareStatement(
                "INSERT INTO orders (id, customer, phone, address, payment, total, completed, fee, paid, status, created) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            ps.setString(1, o.id());
            ps.setString(2, o.delivery().name());
            ps.setString(3, o.delivery().phone());
            ps.setString(4, o.delivery().address());
            ps.setString(5, o.payment());
            ps.setLong(6, o.total());
            ps.setInt(7, o.completed() ? 1 : 0);
            ps.setLong(8, o.fee());
            ps.setLong(9, o.paid());
            ps.setString(10, o.status().name());
            ps.setString(11, o.created().toString());
            ps.executeUpdate();
        }
        try (PreparedStatement ps = db.prepareStatement(
                "INSERT INTO order_items (order_id, product_id, name, category, material, cents, quantity) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)")) {
            for (Item item : o.items()) {
                Product p = item.product();
                ps.setString(1, o.id());
                ps.setString(2, p.id());
                ps.setString(3, p.name());
                ps.setString(4, p.category());
                ps.setString(5, p.material());
                ps.setLong(6, p.cents());
                ps.setInt(7, item.quantity());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void updateOrder(Order o) throws SQLException {
        try (PreparedStatement ps = db.prepareStatement(
                "UPDATE orders SET status = ?, completed = ?, paid = ? WHERE id = ?")) {
            ps.setString(1, o.status().name());
            ps.setInt(2, o.completed() ? 1 : 0);
            ps.setLong(3, o.paid());
            ps.setString(4, o.id());
            ps.executeUpdate();
        }
    }

    private void insertStaff(String username, Staff s) throws SQLException {
        try (PreparedStatement ps = db.prepareStatement(
                "INSERT INTO staff (username, name, salt, hash, role) VALUES (?, ?, ?, ?, ?)")) {
            ps.setString(1, username);
            ps.setString(2, s.name());
            ps.setBytes(3, s.salt());
            ps.setBytes(4, s.hash());
            ps.setString(5, s.role().name());
            ps.executeUpdate();
        }
    }

    private void write(Work work) {
        try {
            work.run();
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    private void transaction(Work work) {
        write(() -> {
            db.setAutoCommit(false);
            try {
                work.run();
                db.commit();
            } catch (SQLException | RuntimeException e) {
                db.rollback();
                throw e;
            } finally {
                db.setAutoCommit(true);
            }
        });
    }

    /* ---------- validation ---------- */

    private static String clean(String label, String value, int max, boolean required) {
        String v = value == null ? "" : value.strip();
        if (required && v.isEmpty()) throw new IllegalArgumentException("Enter the " + label + ".");
        if (v.length() > max) {
            throw new IllegalArgumentException(
                    Character.toUpperCase(label.charAt(0)) + label.substring(1)
                            + " must be " + max + " characters or fewer.");
        }
        return v;
    }

    /** Strips spaces and punctuation and checks the number looks like a phone number. */
    public static boolean validPhone(String phone) {
        return phone != null && phone.replaceAll("[().\\s-]", "").matches("\\+?[0-9]{7,15}");
    }

    /* ---------- photos (stored as PNG bytes) ---------- */

    private static byte[] encode(BufferedImage image) {
        if (image == null) return null;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            if (!ImageIO.write(Images.shrink(image), "png", out)) {
                throw new IllegalStateException("Cannot save this image.");
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot save this image.", e);
        }
        return out.toByteArray();
    }

    private static BufferedImage decode(byte[] bytes) {
        if (bytes == null || bytes.length == 0) return null;
        try {
            return ImageIO.read(new ByteArrayInputStream(bytes));
        } catch (IOException e) {
            return null;
        }
    }

    /* ---------- products ---------- */

    public List<Product> products() {
        return List.copyOf(inventory.values());
    }

    public boolean has(String id) {
        return inventory.containsKey(id);
    }

    /** Distinct categories, alphabetical, for the filter chips. */
    public List<String> categories() {
        return inventory.values().stream().map(Product::category).distinct().sorted().toList();
    }

    /** Current photo of a product, so old orders show it too. Null if none or deleted. */
    public BufferedImage photoOf(String id) {
        Product p = inventory.get(id);
        return p == null ? null : p.photo();
    }

    public void save(Product input, boolean editing) {
        String id = clean("furniture ID", input.id(), 20, true);
        if (!id.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("Use only letters, numbers, - and _ in the furniture ID.");
        }
        Product p = new Product(id,
                clean("furniture name", input.name(), MAX_NAME, true),
                clean("category", input.category(), 30, true),
                clean("material", input.material(), 40, true),
                clean("size", input.size(), 60, false),
                clean("description", input.description(), MAX_DESCRIPTION, false),
                input.cents(), input.stock(), input.photo());
        if (!editing && has(id)) throw new IllegalArgumentException("That furniture ID already exists.");
        if (editing && !has(id)) throw new IllegalArgumentException("That item no longer exists.");
        if (!editing && p.photo() == null) throw new IllegalArgumentException("Choose a product photo.");
        if (p.cents() <= 0 || p.cents() > 100_000_000L || p.stock() < 0 || p.stock() > 1_000_000) {
            throw new IllegalArgumentException("Price: ₱0.01 to ₱1,000,000. Stock: 0 to 1,000,000.");
        }
        write(() -> upsertProduct(p));
        inventory.put(p.id(), p);
        if (quantity(p.id()) > p.stock()) {
            if (p.stock() == 0) cart.remove(p.id());
            else cart.put(p.id(), p.stock());
        }
    }

    public void delete(String id) {
        write(() -> deleteProduct(id));
        inventory.remove(id);
        cart.remove(id);
    }

    /* ---------- cart ---------- */

    public int quantity(String id) {
        return cart.getOrDefault(id, 0);
    }

    public void addToCart(String id, int units) {
        Product p = inventory.get(id);
        if (p == null || units <= 0 || units > p.stock() - quantity(id)) {
            throw new IllegalArgumentException("That quantity is not available.");
        }
        cart.merge(id, units, Integer::sum);
    }

    public void remove(String id) {
        cart.remove(id);
    }

    public List<Item> items() {
        return cart.entrySet().stream()
                .map(e -> new Item(inventory.get(e.getKey()), e.getValue()))
                .toList();
    }

    /** Cart total before delivery fee. */
    public long total() {
        return items().stream().mapToLong(Item::subtotal).sum();
    }

    /* ---------- orders ---------- */

    /** Next free order number: one more than the highest existing ORD-### (safe after deletes). */
    private int nextOrderNumber() {
        int max = 0;
        for (String id : orders.keySet()) {
            try {
                max = Math.max(max, Integer.parseInt(id.substring(id.indexOf('-') + 1)));
            } catch (NumberFormatException ignored) {
                // not an ORD-### id; skip it
            }
        }
        return max + 1;
    }

    public Order placeOrder(Delivery delivery, String payment, long fee) {
        List<Item> items = items();
        if (items.isEmpty()) throw new IllegalArgumentException("Your cart is empty.");
        if (!List.of(ShopInfo.PAY_COD, ShopInfo.PAY_ONLINE, ShopInfo.PAY_DOWN).contains(payment)) {
            throw new IllegalArgumentException("Choose a payment method.");
        }
        if (fee < 0) throw new IllegalArgumentException("Invalid delivery fee.");
        Delivery clean = new Delivery(
                clean("customer name", delivery.name(), MAX_NAME, true),
                clean("contact number", delivery.phone(), 30, true),
                clean("address", delivery.address(), MAX_ADDRESS, true));
        if (!validPhone(clean.phone())) throw new IllegalArgumentException("Enter a valid contact number.");
        List<Product> updated = new ArrayList<>();
        for (Item item : items) {
            Product p = item.product();
            if (item.quantity() > p.stock()) {
                throw new IllegalArgumentException("Not enough stock for " + p.name() + ".");
            }
            updated.add(p.withStock(p.stock() - item.quantity()));
        }
        Order order = new Order(
                String.format(Locale.ROOT, "ORD-%03d", nextOrderNumber()),
                clean, payment, items, fee, 0, Status.PENDING, LocalDateTime.now().withNano(0)
        );
        transaction(() -> {
            for (Product p : updated) updateStock(p.id(), p.stock());
            insertOrder(order);
        });
        for (Product p : updated) inventory.put(p.id(), p);
        orders.put(order.id(), order);
        cart.clear();
        return order;
    }

    /** Newest first. */
    public List<Order> orders() {
        List<Order> result = new ArrayList<>(orders.values());
        Collections.reverse(result);
        return result;
    }

    /** Moves an order to a new step. Returns the updated order. */
    public Order setStatus(Order o, Status status) {
        Order stored = orders.get(o.id());
        if (stored == null) throw new IllegalArgumentException("That order no longer exists.");
        Order changed = stored.withStatus(status);
        write(() -> updateOrder(changed));
        orders.put(changed.id(), changed);
        return changed;
    }

    /** Moves an order to its next step (Pending, Preparing, Out for delivery, Completed). */
    public Order advance(Order o) {
        Status next = o.status().next();
        return next == null ? o : setStatus(o, next);
    }

    /** Records money received for an order (a down payment or the balance). */
    public Order recordPayment(Order o, long cents) {
        Order stored = orders.get(o.id());
        if (stored == null) throw new IllegalArgumentException("That order no longer exists.");
        if (cents <= 0) throw new IllegalArgumentException("Enter an amount above zero.");
        if (cents > stored.balance()) {
            throw new IllegalArgumentException("That is more than the balance of " + Money.format(stored.balance()) + ".");
        }
        Order changed = stored.withPaid(stored.paid() + cents);
        write(() -> updateOrder(changed));
        orders.put(changed.id(), changed);
        return changed;
    }

    /**
     * Deletes an order record. An order that is not completed is treated as cancelled, so its
     * items go back into stock; a completed order is only removed from the records.
     */
    public void deleteOrder(Order o) {
        Order stored = orders.get(o.id());
        if (stored == null) return;
        List<Product> restored = new ArrayList<>();
        if (!stored.completed()) {
            for (Item item : stored.items()) {
                Product current = inventory.get(item.product().id());
                if (current != null) restored.add(current.withStock(current.stock() + item.quantity()));
            }
        }
        transaction(() -> {
            for (Product p : restored) updateStock(p.id(), p.stock());
            try (PreparedStatement ps = db.prepareStatement("DELETE FROM order_items WHERE order_id = ?")) {
                ps.setString(1, stored.id());
                ps.executeUpdate();
            }
            try (PreparedStatement ps = db.prepareStatement("DELETE FROM orders WHERE id = ?")) {
                ps.setString(1, stored.id());
                ps.executeUpdate();
            }
        });
        for (Product p : restored) inventory.put(p.id(), p);
        orders.remove(stored.id());
    }

    /* ---------- quote requests ---------- */

    public Quote addQuote(String name, String phone, String item, String size, String notes) {
        String n = clean("your name", name, MAX_NAME, true);
        String ph = clean("contact number", phone, 30, true);
        if (!validPhone(ph)) throw new IllegalArgumentException("Enter a valid contact number.");
        String what = clean("item you need", item, 100, true);
        String sz = clean("size", size, 60, false);
        String nt = clean("notes", notes, MAX_NOTES, false);
        LocalDateTime now = LocalDateTime.now().withNano(0);
        int[] id = new int[1];
        write(() -> {
            try (PreparedStatement ps = db.prepareStatement(
                    "INSERT INTO quotes (customer, phone, item, size, notes, created, handled) "
                            + "VALUES (?, ?, ?, ?, ?, ?, 0)")) {
                ps.setString(1, n);
                ps.setString(2, ph);
                ps.setString(3, what);
                ps.setString(4, sz);
                ps.setString(5, nt);
                ps.setString(6, now.toString());
                ps.executeUpdate();
            }
            try (Statement s = db.createStatement(); ResultSet r = s.executeQuery("SELECT LAST_INSERT_ID()")) {
                if (r.next()) id[0] = r.getInt(1);
            }
        });
        Quote q = new Quote(id[0], n, ph, what, sz, nt, now, false);
        quotes.put(q.id(), q);
        return q;
    }

    /** Newest first. */
    public List<Quote> quotes() {
        List<Quote> result = new ArrayList<>(quotes.values());
        Collections.reverse(result);
        return result;
    }

    public void setQuoteHandled(int id, boolean handled) {
        Quote q = quotes.get(id);
        if (q == null) return;
        write(() -> {
            try (PreparedStatement ps = db.prepareStatement("UPDATE quotes SET handled = ? WHERE id = ?")) {
                ps.setInt(1, handled ? 1 : 0);
                ps.setInt(2, id);
                ps.executeUpdate();
            }
        });
        quotes.put(id, new Quote(q.id(), q.name(), q.phone(), q.item(), q.size(), q.notes(), q.created(), handled));
    }

    public void deleteQuote(int id) {
        write(() -> {
            try (PreparedStatement ps = db.prepareStatement("DELETE FROM quotes WHERE id = ?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
            }
        });
        quotes.remove(id);
    }

    /* ---------- staff accounts ---------- */

    public void addStaff(String name, String username, char[] password, Role role) {
        String key = username.strip().toLowerCase(Locale.ROOT);
        String cleanName = clean("full name", name, 60, true);
        if (!key.matches("[a-z0-9._-]{3,30}")) {
            throw new IllegalArgumentException(
                    "Username: 3 to 30 characters, using letters, numbers, dot, dash or underscore.");
        }
        if (password.length < 8 || password.length > 128) {
            throw new IllegalArgumentException("The password must be 8 to 128 characters.");
        }
        if (staff.containsKey(key)) throw new IllegalArgumentException("That username already exists.");
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        Staff account = new Staff(cleanName, role, salt, hash(password, salt));
        write(() -> insertStaff(key, account));
        staff.put(key, account);
    }

    /** Returns the signed-in account, or null when the username or password is wrong. */
    public Account login(String username, char[] password) {
        String key = username.strip().toLowerCase(Locale.ROOT);
        Staff account = staff.get(key);
        if (account == null) return null;
        byte[] candidate = hash(password, account.salt());
        try {
            return MessageDigest.isEqual(account.hash(), candidate)
                    ? new Account(key, account.name(), account.role()) : null;
        } finally {
            Arrays.fill(candidate, (byte) 0);
        }
    }

    public List<Account> accounts() {
        return staff.entrySet().stream()
                .map(e -> new Account(e.getKey(), e.getValue().name(), e.getValue().role()))
                .toList();
    }

    private static byte[] hash(char[] password, byte[] salt) {
        PBEKeySpec input = new PBEKeySpec(password, salt, 100_000, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(input).getEncoded();
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException(e);
        } finally {
            input.clearPassword();
        }
    }

    /* ---------- backup ---------- */

    /** Exports the whole database into the folder as furnitrack-backup-YYYY-MM-DD-HHMMSS.sql. */
    public Path backup(Path folder) {
        try {
            Files.createDirectories(folder);
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss"));
            Path target = folder.resolve("furnitrack-backup-" + stamp + ".sql");

            // Ask the server where it is installed, so this works wherever XAMPP is.
            String home;
            try (Statement s = db.createStatement();
                 ResultSet r = s.executeQuery("SELECT @@basedir")) {
                r.next();
                home = r.getString(1);
            }
            Process dump = new ProcessBuilder(
                    Path.of(home, "bin", "mysqldump").toString(),
                    "--host=localhost", "--port=3306", "--user=" + DB_USER,
                    "--hex-blob", "--single-transaction",
                    "--result-file=" + target.toAbsolutePath(),
                    "furnitrack")
                    .inheritIO()
                    .start();
            if (dump.waitFor() != 0) {
                throw new IllegalStateException("Backup failed. Check the terminal for the reason.");
            }
            return target;
        } catch (IOException | SQLException e) {
            throw new IllegalStateException("Backup failed: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Backup was interrupted.", e);
        }
    }

    public static String money(long cents) {
        return Money.format(cents);
    }
}